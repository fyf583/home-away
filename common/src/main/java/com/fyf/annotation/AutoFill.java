package com.fyf.annotation;

import com.fyf.enumeration.OperateType;

import java.lang.annotation.*;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoFill {
    OperateType value();
}
