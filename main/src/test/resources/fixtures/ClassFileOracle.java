/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
import java.lang.classfile.AttributedElement;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassHierarchyResolver;
import java.lang.classfile.CodeModel;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.LookupSwitchInstruction;
import java.lang.classfile.instruction.SwitchCase;
import java.lang.classfile.instruction.TableSwitchInstruction;
import java.lang.constant.DynamicConstantDesc;
import java.util.ArrayList;
import java.util.List;

/**
 * Independently verifies fixture bytes using the JDK 24 Class-File API.
 */
public final class ClassFileOracle {
    /**
     * Prevents instantiation.
     */
    private ClassFileOracle() {
    }

    /**
     * Verifies the code and returns symbolic metadata unaffected by probe offsets or constant pool numbering.
     *
     * @param bytes the class file to verify
     * @return the class, member and instruction properties that coverage must preserve
     */
    public static List<Object> inspect(byte[] bytes) {
        var resolver = ClassHierarchyResolver.ofResourceParsing(ClassFileOracle.class.getClassLoader());
        var api = ClassFile.of(ClassFile.ClassHierarchyResolverOption.of(resolver));
        var model = api.parse(bytes);
        var errors = api.verify(model);
        if (!errors.isEmpty()) {
            throw new AssertionError(model.thisClass().asInternalName() + ": " + errors, errors.get(0));
        }

        List<Object> properties = new ArrayList<>();
        properties.add(List.of(model.thisClass().asSymbol(), model.majorVersion(), model.minorVersion(),
                model.flags().flagsMask(), model.superclass().map(ClassEntry::asSymbol),
                model.interfaces().stream().map(ClassEntry::asSymbol).toList(), signature(model)));
        model.findAttribute(Attributes.sourceFile()).ifPresent(a -> properties.add(a.sourceFile().stringValue()));
        model.findAttribute(Attributes.permittedSubclasses()).ifPresent(a -> properties.add(
                List.of("permits", a.permittedSubclasses().stream().map(ClassEntry::asSymbol).toList())));
        model.findAttribute(Attributes.record()).ifPresent(a -> a.components().forEach(component -> properties.add(
                List.of("component", component.name().stringValue(), component.descriptor().stringValue(),
                        signature(component)))));
        for (var field : model.fields()) {
            properties.add(List.of("field", field.fieldName().stringValue(), field.fieldTypeSymbol(),
                    field.flags().flagsMask(), signature(field)));
        }
        for (var method : model.methods()) {
            properties.add(List.of("method", method.methodName().stringValue(), method.methodTypeSymbol(),
                    method.flags().flagsMask(), signature(method)));
            method.findAttribute(Attributes.exceptions()).ifPresent(a -> properties.add(
                    List.of("throws", a.exceptions().stream().map(ClassEntry::asSymbol).toList())));
            method.code().ifPresent(code -> inspectCode(code, properties));
        }
        return properties;
    }

    /**
     * Reads a generic signature separately from the erased descriptor.
     *
     * @param element the class, field, method or record component
     * @return the generic signature, or an empty string when absent
     */
    private static String signature(AttributedElement element) {
        return element.findAttribute(Attributes.signature()).map(a -> a.signature().stringValue()).orElse("");
    }

    /**
     * Collects symbolic bootstrap arguments, switch keys and exception types without comparing probe instructions.
     *
     * @param code the method body
     * @param properties the properties of the enclosing class
     */
    private static void inspectCode(CodeModel code, List<Object> properties) {
        for (var handler : code.exceptionHandlers()) {
            properties.add(List.of("catch", handler.catchType().map(ClassEntry::asSymbol)));
        }
        for (var instruction : code) {
            if (instruction instanceof InvokeDynamicInstruction call) {
                properties.add(List.of("invokedynamic", call.name().stringValue(), call.typeSymbol(),
                        call.bootstrapMethod(), call.bootstrapArgs()));
            } else if (instruction instanceof ConstantInstruction load
                    && load.constantValue() instanceof DynamicConstantDesc<?> constant) {
                properties.add(List.of("condy", constant));
            } else if (instruction instanceof TableSwitchInstruction table) {
                properties.add(List.of("tableswitch", table.lowValue(), table.highValue()));
            } else if (instruction instanceof LookupSwitchInstruction lookup) {
                properties.add(List.of("lookupswitch", lookup.cases().stream().map(SwitchCase::caseValue).toList()));
            }
        }
    }
}
