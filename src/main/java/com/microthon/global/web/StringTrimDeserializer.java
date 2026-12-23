package com.microthon.global.web;

import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.BeanProperty;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.jdk.StringDeserializer;
import tools.jackson.databind.deser.std.StdScalarDeserializer;

/** JSON 문자열의 앞뒤 공백을 지웁니다. {@link KeepWhitespace}가 붙은 필드는 그대로 둡니다. */
@JacksonComponent
public class StringTrimDeserializer extends StdScalarDeserializer<String> {

  public StringTrimDeserializer() {
    super(String.class);
  }

  @Override
  public String deserialize(JsonParser parser, DeserializationContext context) {
    String value = StringDeserializer.instance.deserialize(parser, context);
    return value == null ? null : value.strip();
  }

  @Override
  public ValueDeserializer<?> createContextual(
      DeserializationContext context, BeanProperty property) {
    if (property != null && property.getAnnotation(KeepWhitespace.class) != null) {
      return StringDeserializer.instance;
    }
    return this;
  }
}
