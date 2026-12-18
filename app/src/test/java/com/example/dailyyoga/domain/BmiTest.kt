package com.example.dailyyoga.domain

import com.example.dailyyoga.domain.model.BmiCategory
import com.example.dailyyoga.domain.usecase.Bmi
import com.example.dailyyoga.domain.usecase.HeightInputError
import com.example.dailyyoga.domain.usecase.HeightInputException
import com.example.dailyyoga.domain.usecase.Heights
import org.junit.Assert.assertEquals
import org.junit.Test

class BmiTest {

    private fun heightError(result: Result<Double>) = (result.exceptionOrNull() as HeightInputException).error

    @Test fun calculate_usesKgOverMetresSquared() {
        val bmi = Bmi.calculate(weightKg = 70.0, heightCm = 175.0)
        assertEquals(22.9, bmi.value, 0.0) // 70 / 1.75^2 = 22.857
        assertEquals(BmiCategory.NORMAL, bmi.category)
        assertEquals(56.66, bmi.healthyMinKg, 0.01) // 18.5 * 1.75^2
        assertEquals(76.26, bmi.healthyMaxKg, 0.01) // 24.9 * 1.75^2
    }

    @Test fun categories_followWhoCutOffsOnTheRoundedValue() {
        // 1 m tall, so BMI equals the weight.
        assertEquals(BmiCategory.UNDERWEIGHT, Bmi.calculate(18.4, 100.0).category)
        assertEquals(BmiCategory.NORMAL, Bmi.calculate(18.5, 100.0).category)
        assertEquals(BmiCategory.NORMAL, Bmi.calculate(24.94, 100.0).category) // shows 24.9
        assertEquals(BmiCategory.OVERWEIGHT, Bmi.calculate(24.96, 100.0).category) // shows 25.0
        assertEquals(BmiCategory.OVERWEIGHT, Bmi.calculate(29.9, 100.0).category)
        assertEquals(BmiCategory.OBESE, Bmi.calculate(30.0, 100.0).category)
    }

    @Test fun parseCm() {
        assertEquals(170.0, Heights.parseCm("170").getOrThrow(), 0.0)
        assertEquals(170.5, Heights.parseCm("170,5").getOrThrow(), 0.0)
        assertEquals(HeightInputError.EMPTY, heightError(Heights.parseCm(" ")))
        assertEquals(HeightInputError.INVALID, heightError(Heights.parseCm("1.7.0")))
        assertEquals(HeightInputError.OUT_OF_RANGE, heightError(Heights.parseCm("40")))
        assertEquals(HeightInputError.OUT_OF_RANGE, heightError(Heights.parseCm("251")))
    }

    @Test fun parseFeetInches_andBack() {
        assertEquals(170.2, Heights.parseFeetInches("5", "7").getOrThrow(), 0.0) // 67 in = 170.18 cm
        assertEquals(152.4, Heights.parseFeetInches("5", "").getOrThrow(), 0.0)
        assertEquals(HeightInputError.EMPTY, heightError(Heights.parseFeetInches("", "7")))
        assertEquals(HeightInputError.INVALID, heightError(Heights.parseFeetInches("5", "12")))
        assertEquals(HeightInputError.OUT_OF_RANGE, heightError(Heights.parseFeetInches("9", "0")))
        assertEquals(5 to 7, Heights.toFeetInches(170.2))
        assertEquals(6 to 0, Heights.toFeetInches(182.6)) // 71.9 in rounds to 6 ft 0 in
    }
}
