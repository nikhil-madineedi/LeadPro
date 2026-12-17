package com.recovery.crm.dto;

import java.util.List;

public class FollowUpsResponseDto {
    private List<FollowUpItemDto> overdue;
    private List<FollowUpItemDto> today;
    private List<FollowUpItemDto> tomorrow;
    private List<FollowUpItemDto> upcoming;
    private List<FollowUpItemDto> completed;
    private List<PtpRecordDto> overduePtpsForVerification;

    public List<FollowUpItemDto> getOverdue() {
        return overdue;
    }

    public void setOverdue(List<FollowUpItemDto> overdue) {
        this.overdue = overdue;
    }

    public List<FollowUpItemDto> getToday() {
        return today;
    }

    public void setToday(List<FollowUpItemDto> today) {
        this.today = today;
    }

    public List<FollowUpItemDto> getTomorrow() {
        return tomorrow;
    }

    public void setTomorrow(List<FollowUpItemDto> tomorrow) {
        this.tomorrow = tomorrow;
    }

    public List<FollowUpItemDto> getUpcoming() {
        return upcoming;
    }

    public void setUpcoming(List<FollowUpItemDto> upcoming) {
        this.upcoming = upcoming;
    }

    public List<PtpRecordDto> getOverduePtpsForVerification() {
        return overduePtpsForVerification;
    }

    public void setOverduePtpsForVerification(List<PtpRecordDto> overduePtpsForVerification) {
        this.overduePtpsForVerification = overduePtpsForVerification;
    }

    public List<FollowUpItemDto> getCompleted() {
        return completed;
    }

    public void setCompleted(List<FollowUpItemDto> completed) {
        this.completed = completed;
    }
}
