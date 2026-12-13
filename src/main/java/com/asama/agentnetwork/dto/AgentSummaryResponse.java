package com.asama.agentnetwork.dto;

import java.util.Set;

public class AgentSummaryResponse {

    private Long agentId;
    private String agentName;
    private String companyName;
    private String industry;
    private Set<String> interests;

    public AgentSummaryResponse(
            Long agentId,
            String agentName,
            String companyName,
            String industry,
            Set<String> interests) {

        this.agentId = agentId;
        this.agentName = agentName;
        this.companyName = companyName;
        this.industry = industry;
        this.interests = interests;
    }

    public Long getAgentId() {
        return agentId;
    }

    public String getAgentName() {
        return agentName;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getIndustry() {
        return industry;
    }

    public Set<String> getInterests() {
        return interests;
    }
}