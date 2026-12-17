package com.recovery.crm.dto;

import java.util.List;

public class FilterOptionsDto {
    private List<String> states;
    private List<String> cities;
    private List<String> cdBuckets;
    private List<String> occupations;
    private List<String> agencies;
    private List<String> banks;
    private List<String> recoveryStatuses;

    public List<String> getStates() {
        return states;
    }

    public void setStates(List<String> states) {
        this.states = states;
    }

    public List<String> getCities() {
        return cities;
    }

    public void setCities(List<String> cities) {
        this.cities = cities;
    }

    public List<String> getCdBuckets() {
        return cdBuckets;
    }

    public void setCdBuckets(List<String> cdBuckets) {
        this.cdBuckets = cdBuckets;
    }

    public List<String> getOccupations() {
        return occupations;
    }

    public void setOccupations(List<String> occupations) {
        this.occupations = occupations;
    }

    public List<String> getAgencies() {
        return agencies;
    }

    public void setAgencies(List<String> agencies) {
        this.agencies = agencies;
    }

    public List<String> getBanks() {
        return banks;
    }

    public void setBanks(List<String> banks) {
        this.banks = banks;
    }

    public List<String> getRecoveryStatuses() {
        return recoveryStatuses;
    }

    public void setRecoveryStatuses(List<String> recoveryStatuses) {
        this.recoveryStatuses = recoveryStatuses;
    }
}
