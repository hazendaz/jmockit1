/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Class ClassInDefaultPackage.
 */
@SuppressWarnings({ "DefaultPackage", "EnumOrdinal" })
public class ClassInDefaultPackage {
    /** The logger. */
    private static final Logger logger = LoggerFactory.getLogger(ClassInDefaultPackage.class);

    /** The Constant CONSTANT. */
    public static final int CONSTANT = 123;

    /**
     * Instantiates a new class in default package.
     */
    public ClassInDefaultPackage() {
    }

    /**
     * The Enum NestedEnum.
     */
    public enum NestedEnum {

        /** The First. */
        First,

        /** The Second. */
        Second() {
            @Override
            public String toString() {
                return "2nd";
            }
        };

        static {
            logger.info("test");
        }
    }

    /**
     * Do something.
     *
     * @param value
     *            the value
     *
     * @return true, if successful
     */
    public boolean doSomething(NestedEnum value) {
        switch (value) {
            case First:
                return true;

            case Second:
                break;
        }

        return value.ordinal() == CONSTANT;
    }
}
