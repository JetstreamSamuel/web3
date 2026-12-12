package com.app.web;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;

import java.math.BigDecimal;

@FacesConverter("decimalInput")
public class DecimalInput implements Converter<BigDecimal> {
    @Override
    public BigDecimal getAsObject(FacesContext context, UIComponent component, String value) {
        String raw = value == null ? "" : value.strip();
        if (raw.isEmpty()) {
            return null;
        }
        if (raw.length() > 50 || !raw.matches("[+-]?[0-9]+([.,][0-9]+)?")) {
            throw new ConverterException(new FacesMessage(
                    FacesMessage.SEVERITY_ERROR, "Введите десятичное число", null));
        }
        return new BigDecimal(raw.replace(',', '.'));
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }
}