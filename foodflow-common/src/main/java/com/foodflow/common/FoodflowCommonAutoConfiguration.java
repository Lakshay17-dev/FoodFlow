package com.foodflow.common;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

import com.foodflow.common.security.JwtSupportConfig;
import com.foodflow.common.web.GlobalExceptionHandler;

@AutoConfiguration
@Import({JwtSupportConfig.class, GlobalExceptionHandler.class})
public class FoodflowCommonAutoConfiguration {
}