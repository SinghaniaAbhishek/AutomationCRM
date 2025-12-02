package com.crm.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.OffsetDateTime;
import java.util.List;

public class TicketDto {

    public Long ticketId;
    public String title;
    public String description;

    public Long categoryId;
    public String categoryName;

    public Long priorityId;
    public String priorityName;
    public Integer prioritySlaHours;

    public Long statusId;
    public String statusName;
    public Boolean closedState;

    public Long requesterId;
    public String requesterName;

    public Long assigneeId;
    public String assigneeName;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    public OffsetDateTime dueAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    public OffsetDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    public OffsetDateTime updatedAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    public OffsetDateTime resolvedAt;

    public List<TicketCommentDto> comments;

    public static class TicketCommentDto {
        public Long commentId;
        public Long authorId;
        public String authorName;
        public String body;
        public boolean internal;
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
        public OffsetDateTime createdAt;
    }
}