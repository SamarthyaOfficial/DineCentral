package com.dinecentral.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class ConditionDetectorTest {

    @Test
    void understandsPlainWords() {
        assertThat(ConditionDetector.detect("I have diabetes")).containsExactly(Condition.DIABETES);
        assertThat(ConditionDetector.detect("my dad has high blood pressure, needs low salt")).containsExactly(Condition.HIGH_BLOOD_PRESSURE);
        assertThat(ConditionDetector.detect("I can't eat spicy food")).containsExactly(Condition.NO_SPICE);
        assertThat(ConditionDetector.detect("allergic to nuts and I am lactose intolerant"))
                .containsExactlyInAnyOrder(Condition.NUT_ALLERGY, Condition.LACTOSE_FREE);
        assertThat(ConditionDetector.detect("I have GERD")).containsExactly(Condition.ACID_REFLUX);
        assertThat(ConditionDetector.detect("coeliac")).containsExactly(Condition.GLUTEN_FREE);
        assertThat(ConditionDetector.detect("pure veg please")).containsExactly(Condition.VEGETARIAN);
    }

    @Test
    void findsSeveralAtOnceAndIgnoresCase() {
        Set<Condition> found = ConditionDetector.detect("DIABETES and a Shellfish allergy, also high cholesterol");
        assertThat(found).containsExactlyInAnyOrder(Condition.DIABETES, Condition.SHELLFISH_ALLERGY, Condition.HEART_CHOLESTEROL);
    }

    @Test
    void ordinaryRequestsMatchNothing() {
        assertThat(ConditionDetector.detect("something crunchy for dinner")).isEmpty();
        assertThat(ConditionDetector.detect("")).isEmpty();
        assertThat(ConditionDetector.detect(null)).isEmpty();
    }
}
