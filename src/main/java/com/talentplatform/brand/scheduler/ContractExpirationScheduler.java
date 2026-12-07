package com.talentplatform.brand.scheduler;

import com.talentplatform.brand.service.BrandProfessionalContractService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Daily background check for Brand-Professional contracts approaching expiration
 * or past their end date, sending simultaneous alerts to both workspaces.
 */
@Component
public class ContractExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ContractExpirationScheduler.class);
    private final BrandProfessionalContractService contractService;

    public ContractExpirationScheduler(BrandProfessionalContractService contractService) {
        this.contractService = contractService;
    }

    @Scheduled(cron = "0 0 8 * * *")
    public void checkContractExpirationsDaily() {
        int alerts = contractService.runDailyExpirationCheck();
        if (alerts > 0) {
            log.info("ContractExpirationScheduler sent {} dual expiration alerts.", alerts);
        }
    }
}
