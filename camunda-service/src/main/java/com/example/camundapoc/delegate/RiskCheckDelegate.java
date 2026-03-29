package com.example.camundapoc.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component("riskCheckDelegate")
public class RiskCheckDelegate implements JavaDelegate {

    private static final Logger LOG = LoggerFactory.getLogger(RiskCheckDelegate.class);
    private final Random random = new Random();

    @Override
    public void execute(DelegateExecution execution) {
        String firstName = (String) execution.getVariable("firstName");
        String lastName = (String) execution.getVariable("lastName");

        // 10% probability that risk rating is available
        boolean riskAvailable = random.nextInt(100) < 10;

        if (riskAvailable) {
            String riskRating = determineRiskRating();
            execution.setVariable("riskRating", riskRating);
            execution.setVariable("riskAvailable", true);
            LOG.info("Risk rating available for {} {}: {}", firstName, lastName, riskRating);
        } else {
            execution.setVariable("riskAvailable", false);
            LOG.info("Risk rating not yet available for {} {}, will retry...", firstName, lastName);
        }
    }

    private String determineRiskRating() {
        int roll = random.nextInt(100);
        if (roll < 50) {
            return "Low";
        } else if (roll < 80) {
            return "Medium";
        } else {
            return "High";
        }
    }
}
