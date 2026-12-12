package com.ruda.wcp.module.system.user.dto.response;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class UserWorkspace {
    private UserWorkspace() {}
    public record Summary(long total, long normal, long locked, long inactive) {}
    public record Concurrent(String department, String duty, LocalDate from, LocalDate to) {}
    public record Event(String type, String result, LocalDateTime at) {}
    public record Activity(List<Event> logins, List<Event> changes, List<Concurrent> concurrent) {}
}
