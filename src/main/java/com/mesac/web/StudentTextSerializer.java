package com.mesac.web;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;

/** Put on free text (a match recap): for the public, students' full names in it become initials. */
public class StudentTextSerializer extends JsonSerializer<String> {
    @Override
    public void serialize(String value, JsonGenerator gen, SerializerProvider provider) throws IOException {
        gen.writeString(StudentNames.showFull() ? value : StudentNames.maskText(value));
    }
}
