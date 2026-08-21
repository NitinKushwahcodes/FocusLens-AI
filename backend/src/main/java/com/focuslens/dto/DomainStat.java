package com.focuslens.dto;

public class DomainStat {

    private String domain;
    private Long count;
    private Integer minutes;

    public DomainStat() {
    }

    public DomainStat(String domain, Long count, Integer minutes) {
        this.domain = domain;
        this.count = count;
        this.minutes = minutes;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public Long getCount() {
        return count;
    }

    public void setCount(Long count) {
        this.count = count;
    }

    public Integer getMinutes() {
        return minutes;
    }

    public void setMinutes(Integer minutes) {
        this.minutes = minutes;
    }
}
