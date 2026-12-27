package com.trustage.job.service.assignment;

import com.trustage.job.entity.Job;
import com.trustage.job.exception.JobNotActiveException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssignmentRuleTests {
    private final List<String> checked = new ArrayList<>();

    @Test
    void rulesRunInTheOrderTheyAreLinked() {
        AssignmentRule first = rule("first", false);
        first.then(rule("second", false)).then(rule("third", false));

        first.handle(new Job(), 1L);

        assertThat(checked).containsExactly("first", "second", "third");
    }

    @Test
    void brokenRuleStopsTheChain() {
        AssignmentRule first = rule("first", false);
        first.then(rule("second", true)).then(rule("third", false));

        assertThatThrownBy(() -> first.handle(new Job(), 1L)).isInstanceOf(JobNotActiveException.class);

        assertThat(checked).containsExactly("first", "second");
    }

    private AssignmentRule rule(String name, boolean broken) {
        return new AssignmentRule() {
            @Override
            protected void check(Job job, Long workerId) {
                checked.add(name);

                if (broken) {
                    throw new JobNotActiveException(1L);
                }
            }
        };
    }
}
