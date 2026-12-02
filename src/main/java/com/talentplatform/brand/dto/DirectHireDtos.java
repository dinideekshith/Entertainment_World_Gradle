package com.talentplatform.brand.dto;

import java.math.BigDecimal;
import java.util.List;

public class DirectHireDtos {

    public static class RoleSlotItemDto {
        private String roleTitle;
        private String skillCategory;
        private int headcountNeeded = 1;
        private BigDecimal rateInr = BigDecimal.ZERO;
        private String rateType = "FIXED";
        private String usageRights;
        private String auditionPrompt;

        public String getRoleTitle() { return roleTitle; }
        public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
        public String getSkillCategory() { return skillCategory; }
        public void setSkillCategory(String skillCategory) { this.skillCategory = skillCategory; }
        public int getHeadcountNeeded() { return headcountNeeded; }
        public void setHeadcountNeeded(int headcountNeeded) { this.headcountNeeded = headcountNeeded; }
        public BigDecimal getRateInr() { return rateInr; }
        public void setRateInr(BigDecimal rateInr) { this.rateInr = rateInr; }
        public String getRateType() { return rateType; }
        public void setRateType(String rateType) { this.rateType = rateType; }
        public String getUsageRights() { return usageRights; }
        public void setUsageRights(String usageRights) { this.usageRights = usageRights; }
        public String getAuditionPrompt() { return auditionPrompt; }
        public void setAuditionPrompt(String auditionPrompt) { this.auditionPrompt = auditionPrompt; }
    }

    public static class CreateMultiSlotCampaignRequest {
        private String title;
        private String description;
        private String shootType;
        private String location;
        private String startDate;
        private String endDate;
        private String moodBoardUrl;
        private String professionalTypes;
        private String contractDuration;
        private String deliverables;
        private String applicationInstructions;
        private List<RoleSlotItemDto> slots;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getShootType() { return shootType; }
        public void setShootType(String shootType) { this.shootType = shootType; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getStartDate() { return startDate; }
        public void setStartDate(String startDate) { this.startDate = startDate; }
        public String getEndDate() { return endDate; }
        public void setEndDate(String endDate) { this.endDate = endDate; }
        public String getMoodBoardUrl() { return moodBoardUrl; }
        public void setMoodBoardUrl(String moodBoardUrl) { this.moodBoardUrl = moodBoardUrl; }
        public String getProfessionalTypes() { return professionalTypes; }
        public void setProfessionalTypes(String professionalTypes) { this.professionalTypes = professionalTypes; }
        public String getContractDuration() { return contractDuration; }
        public void setContractDuration(String contractDuration) { this.contractDuration = contractDuration; }
        public String getDeliverables() { return deliverables; }
        public void setDeliverables(String deliverables) { this.deliverables = deliverables; }
        public String getApplicationInstructions() { return applicationInstructions; }
        public void setApplicationInstructions(String applicationInstructions) { this.applicationInstructions = applicationInstructions; }
        public List<RoleSlotItemDto> getSlots() { return slots; }
        public void setSlots(List<RoleSlotItemDto> slots) { this.slots = slots; }
    }

    public static class ApplicationSubmissionDto {
        private Long professionalId;
        private String professionalName;
        private String professionalCategory;
        private String portfolioUrl;
        private BigDecimal proposedQuoteInr;
        private String auditionSubmission;
        private String auditionMediaUrl;

        public Long getProfessionalId() { return professionalId; }
        public void setProfessionalId(Long professionalId) { this.professionalId = professionalId; }
        public String getProfessionalName() { return professionalName; }
        public void setProfessionalName(String professionalName) { this.professionalName = professionalName; }
        public String getProfessionalCategory() { return professionalCategory; }
        public void setProfessionalCategory(String professionalCategory) { this.professionalCategory = professionalCategory; }
        public String getPortfolioUrl() { return portfolioUrl; }
        public void setPortfolioUrl(String portfolioUrl) { this.portfolioUrl = portfolioUrl; }
        public BigDecimal getProposedQuoteInr() { return proposedQuoteInr; }
        public void setProposedQuoteInr(BigDecimal proposedQuoteInr) { this.proposedQuoteInr = proposedQuoteInr; }
        public String getAuditionSubmission() { return auditionSubmission; }
        public void setAuditionSubmission(String auditionSubmission) { this.auditionSubmission = auditionSubmission; }
        public String getAuditionMediaUrl() { return auditionMediaUrl; }
        public void setAuditionMediaUrl(String auditionMediaUrl) { this.auditionMediaUrl = auditionMediaUrl; }
    }

    public static class PaymentDetailsDto {
        private String paymentMethod = "DEMO_ESCROW";
        private String paymentReference;
        private String remarks;

        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
        public String getPaymentReference() { return paymentReference; }
        public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public static class WorkspaceCallSheetDto {
        private String callSheetNotes;
        private String locationPinUrl;

        public String getCallSheetNotes() { return callSheetNotes; }
        public void setCallSheetNotes(String callSheetNotes) { this.callSheetNotes = callSheetNotes; }
        public String getLocationPinUrl() { return locationPinUrl; }
        public void setLocationPinUrl(String locationPinUrl) { this.locationPinUrl = locationPinUrl; }
    }

    public static class DeliverableSubmissionDto {
        private Long directContractId;
        private Long campaignId;
        private Long professionalId;
        private String milestoneTitle;
        private String fileUrl;
        private String submissionNotes;

        public Long getDirectContractId() { return directContractId; }
        public void setDirectContractId(Long directContractId) { this.directContractId = directContractId; }
        public Long getCampaignId() { return campaignId; }
        public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
        public Long getProfessionalId() { return professionalId; }
        public void setProfessionalId(Long professionalId) { this.professionalId = professionalId; }
        public String getMilestoneTitle() { return milestoneTitle; }
        public void setMilestoneTitle(String milestoneTitle) { this.milestoneTitle = milestoneTitle; }
        public String getFileUrl() { return fileUrl; }
        public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
        public String getSubmissionNotes() { return submissionNotes; }
        public void setSubmissionNotes(String submissionNotes) { this.submissionNotes = submissionNotes; }
    }

    public static class RevisionRequestDto {
        private String revisionNotes;

        public String getRevisionNotes() { return revisionNotes; }
        public void setRevisionNotes(String revisionNotes) { this.revisionNotes = revisionNotes; }
    }
}
