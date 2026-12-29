/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
import java.lang.classfile.ClassFile;
import java.lang.classfile.attribute.SourceFileAttribute;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.DynamicConstantDesc;
import java.lang.constant.MethodTypeDesc;

public class CondyFactory {
    public static byte[] build() {
        ClassDesc day = ClassDesc.of("java.time.DayOfWeek");
        var monday = DynamicConstantDesc.ofNamed(ConstantDescs.BSM_ENUM_CONSTANT, "MONDAY", day);
        return ClassFile.of().build(ClassDesc.of("fixture.Schedule"), builder -> builder
                .withFlags(ClassFile.ACC_PUBLIC)
                .with(SourceFileAttribute.of("Schedule.java"))
                .withMethodBody("day", MethodTypeDesc.of(day), ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC,
                        code -> code.lineNumber(1).ldc(monday).areturn()));
    }
}
