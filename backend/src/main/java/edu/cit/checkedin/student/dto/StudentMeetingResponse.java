package edu.cit.checkedin.student.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import edu.cit.checkedin.attendance.AttendanceRecord;
import edu.cit.checkedin.attendance.AttendanceStatus;
import edu.cit.checkedin.attendance.ClassMeeting;
import edu.cit.checkedin.section.SessionType;

/** FR-060: one class meeting as the student sees it: when it was and their status (or No Class). */
public record StudentMeetingResponse(LocalDate meetingDate, SessionType sessionType, LocalTime startTime, LocalTime endTime,
                                     AttendanceStatus status, boolean noClass) {

    public static StudentMeetingResponse from(AttendanceRecord record) {
        ClassMeeting meeting = record.getMeeting();
        return new StudentMeetingResponse(meeting.getMeetingDate(), meeting.getSession().getSessionType(),
                meeting.getSession().getStartTime(), meeting.getSession().getEndTime(), record.getStatus(), meeting.isNoClass());
    }
}
