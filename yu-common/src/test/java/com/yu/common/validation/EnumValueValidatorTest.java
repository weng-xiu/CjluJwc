package com.yu.common.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import com.yu.common.enums.UserStatus;

class EnumValueValidatorTest
{
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static class WritableStatusForm
    {
        @EnumValue(enumClass = UserStatus.class, allowed = {"OK", "DISABLE"})
        private String status;

        private String getStatus() { return status; }
        private void setStatus(String status) { this.status = status; }
    }

    @Test
    void acceptsOnlyExplicitlyWritableEnumCodes()
    {
        WritableStatusForm form = new WritableStatusForm();
        form.setStatus("0");
        assertTrue(validator.validate(form).isEmpty());
        form.setStatus("1");
        assertTrue(validator.validate(form).isEmpty());
        form.setStatus("2");
        assertFalse(validator.validate(form).isEmpty());
        form.setStatus("active");
        assertFalse(validator.validate(form).isEmpty());
    }

    @Test
    void nullIsLeftToNotNullConstraint()
    {
        assertTrue(validator.validate(new WritableStatusForm()).isEmpty());
    }
}
