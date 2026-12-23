package com.example.helpdesk.service;

import com.example.helpdesk.domain.Priority;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PriorityAdvisorTest {

    private final PriorityAdvisor advisor = new PriorityAdvisor();

    @Test
    void detecteLUrgenceMalgreLesAccentsEtLaCasse() {
        assertThat(advisor.suggest("Mon compte est BLOQUÉ").priority()).isEqualTo(Priority.HIGH);
        assertThat(advisor.suggest("Urgent : erreur").priority()).isEqualTo(Priority.CRITICAL);
    }

    @Test
    void ignoreLesMotsPartiels() {
        assertThat(advisor.suggest("Mon commentaire").priority()).isEqualTo(Priority.MEDIUM);
    }
}
