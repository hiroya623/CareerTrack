package com.careertrack.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

import org.springframework.stereotype.Service;

import com.careertrack.dto.ApplicationListItem;
import com.careertrack.dto.CalendarDay;
import com.careertrack.dto.CalendarEvent;
import com.careertrack.dto.CompanyListItem;
import com.careertrack.model.Document;
import com.careertrack.model.Interview;
import com.careertrack.model.Reply;
import com.careertrack.util.DateUtils;

/**
 * カレンダー画面に表示する予定情報を取得・集約するサービスクラス。
 *
 * 企業ごとに保存されている面談・面接情報、書類情報、
 * 応募・選考情報に関連する返信情報を取得し、
 * CalendarEventに変換してまとめる。
 *
 * カレンダー専用のデータはFirestoreに保存しない。
 */
@Service
public class CalendarService {

    /**
     * 週表示の時間軸の開始時刻
     */
    private static final int WEEK_START_HOUR = 7;

    /**
     * 週表示の時間軸の終了時刻
     */
    private static final int WEEK_END_HOUR = 27;

    /**
     * 面談・面接の標準表示時間（分）
     */
    private static final int DEFAULT_DURATION_MINUTES = 60;

    /**
     * 深夜帯を前日の予定として扱う境界時刻
     */
    private static final int NEXT_DAY_BOUNDARY_HOUR = 3;

    private final CompanyService companyService;
    private final InterviewService interviewService;
    private final DocumentService documentService;
    private final ApplicationService applicationService;
    private final ReplyService replyService;

    /**
     * コンストラクタ
     */
    public CalendarService(
            CompanyService companyService,
            InterviewService interviewService,
            DocumentService documentService,
            ApplicationService applicationService,
            ReplyService replyService) {

        this.companyService = companyService;
        this.interviewService = interviewService;
        this.documentService = documentService;
        this.applicationService = applicationService;
        this.replyService = replyService;
    }

    /**
     * ユーザーの予定情報をすべて取得する。
     *
     * @param userId ログインユーザーID
     * @return カレンダー表示用の予定一覧
     */
    public List<CalendarEvent> findAll(String userId) {

        // カレンダーに表示する予定一覧
        List<CalendarEvent> events = new ArrayList<>();

        // ログインユーザーの企業一覧を取得する
        List<CompanyListItem> companies = companyService.findAll(userId);

        // 企業ごとに予定情報を取得する
        for (CompanyListItem company : companies) {

            // 面談・面接予定
            addInterviewEvents(userId, company, events);

            // 書類提出予定・提出期限
            addDocumentEvents(userId, company, events);

            // 返信予定・返信期限
            addReplyEvents(userId, company, events);
        }

        return events;
    }

    /**
     * 面談・面接予定をカレンダーの予定一覧に追加する。
     *
     * @param userId  ログインユーザーID
     * @param company 関連企業情報
     * @param events  カレンダーの予定一覧
     */
    private void addInterviewEvents(
            String userId,
            CompanyListItem company,
            List<CalendarEvent> events) {

        List<Interview> interviews = interviewService.findAll(
                userId,
                company.getId());

        for (Interview interview : interviews) {

            // 日時が未設定の場合は除外する
            if (interview.getInterviewDateTime() == null) {
                continue;
            }

            events.add(
                    createEvent(
                            "INTERVIEW",
                            interview.getInterviewName(),
                            interview.getInterviewDateTime(),
                            company,
                            interview.getId()));
        }
    }

    /**
     * 書類提出予定・提出期限を予定一覧に追加する。
     *
     * @param userId  ログインユーザーID
     * @param company 関連企業情報
     * @param events  カレンダーの予定一覧
     */
    private void addDocumentEvents(
            String userId,
            CompanyListItem company,
            List<CalendarEvent> events) {

        List<Document> documents = documentService.findAll(
                userId,
                company.getId());

        for (Document document : documents) {

            // 提出済みの書類は表示しない
            if ("SUBMITTED".equals(
                    document.getSubmissionStatus())) {

                continue;
            }

            // 書類提出予定日
            if (document.getPlannedSubmissionDate() != null) {

                events.add(
                        createEvent(
                                "DOCUMENT_PLAN",
                                document.getDocumentName()
                                        + "（提出予定）",
                                document.getPlannedSubmissionDate(),
                                company,
                                document.getId()));
            }

            // 書類提出期限日
            if (document.getDeadlineDate() != null) {

                events.add(
                        createEvent(
                                "DOCUMENT_DEADLINE",
                                document.getDocumentName()
                                        + "（提出期限）",
                                document.getDeadlineDate(),
                                company,
                                document.getId()));
            }
        }
    }

    /**
     * 返信予定・返信期限を予定一覧に追加する。
     *
     * @param userId  ログインユーザーID
     * @param company 関連企業情報
     * @param events  カレンダーの予定一覧
     */
    private void addReplyEvents(
            String userId,
            CompanyListItem company,
            List<CalendarEvent> events) {

        // 企業に関連する応募情報を取得する
        List<ApplicationListItem> applications = applicationService.findByCompanyId(
                userId,
                company.getId());

        for (ApplicationListItem application : applications) {

            // 応募情報に関連する返信情報を取得する
            List<Reply> replies = replyService.findAll(
                    userId,
                    application.getId());

            for (Reply reply : replies) {

                // 要返信の情報のみ表示する
                if (!"PENDING".equals(reply.getReplyStatus())) {
                    continue;
                }

                // 返信予定日
                if (reply.getPlannedReplyDate() != null) {

                    events.add(
                            createEvent(
                                    "REPLY_PLAN",
                                    reply.getReplyTitle()
                                            + "（返信予定）",
                                    reply.getPlannedReplyDate(),
                                    company,
                                    reply.getId()));
                }

                // 返信期限日
                if (reply.getDeadlineDate() != null) {

                    events.add(
                            createEvent(
                                    "REPLY_DEADLINE",
                                    reply.getReplyTitle()
                                            + "（返信期限）",
                                    reply.getDeadlineDate(),
                                    company,
                                    reply.getId()));
                }
            }
        }
    }

    /**
     * 指定された年月のカレンダー情報を作成する。
     *
     * 日曜日始まりの6週間分、合計42日分の日付を生成する。
     *
     * @param userId ログインユーザーID
     * @param year   表示する年
     * @param month  表示する月
     * @return 42日分のカレンダー情報
     */
    public List<CalendarDay> findMonth(
            String userId,
            int year,
            int month) {

        // 表示する年月を作成
        YearMonth yearMonth = YearMonth.of(year, month);

        // 対象月の1日を取得
        LocalDate firstDay = yearMonth.atDay(1);

        // カレンダーの開始日（日曜日）を取得
        LocalDate calendarStart = firstDay.minusDays(
                firstDay.getDayOfWeek().getValue() % 7);

        // 対象月の予定一覧を取得
        List<CalendarEvent> events = findAll(userId);

        // カレンダーの日付一覧
        List<CalendarDay> calendarDays = new ArrayList<>();

        // 6週間分の日付を作成
        for (int i = 0; i < 42; i++) {

            LocalDate date = calendarStart.plusDays(i);

            CalendarDay calendarDay = new CalendarDay();

            calendarDay.setDate(date);
            calendarDay.setDayNumber(date.getDayOfMonth());

            // 表示対象の月に含まれる日付かどうか
            calendarDay.setCurrentMonth(
                    YearMonth.from(date).equals(yearMonth));

            // その日に該当する予定を取得
            List<CalendarEvent> dailyEvents = new ArrayList<>();

            for (CalendarEvent event : events) {

                if (event.getEventDate() == null) {
                    continue;
                }

                // Date型をLocalDate型に変換する
                LocalDate eventDate = DateUtils.toLocalDateTime(event.getEventDate())
                        .toLocalDate();

                if (date.equals(eventDate)) {
                    dailyEvents.add(event);
                }
            }

            calendarDay.setEvents(dailyEvents);

            calendarDays.add(calendarDay);
        }

        return calendarDays;
    }

    /**
     * 指定された日付を含む週のカレンダー情報を作成する。
     *
     * 日曜日始まりの7日分の日付を生成する。
     * 面談・面接は7:00～27:00の時間軸に配置する。
     *
     * @param userId       ログインユーザーID
     * @param selectedDate 表示する週に含める日付
     * @return 7日分のカレンダー情報
     */
    public List<CalendarDay> findWeek(
            String userId,
            LocalDate selectedDate) {

        // 指定された日付の週の日曜日を取得
        LocalDate weekStart = selectedDate.minusDays(
                selectedDate.getDayOfWeek().getValue() % 7);

        // ユーザーの予定一覧を取得
        List<CalendarEvent> events = findAll(userId);

        // 週表示用の日付一覧
        List<CalendarDay> calendarDays = new ArrayList<>();

        // 1週間分の日付を作成
        for (int i = 0; i < 7; i++) {

            LocalDate date = weekStart.plusDays(i);

            CalendarDay calendarDay = new CalendarDay();

            calendarDay.setDate(date);
            calendarDay.setDayNumber(date.getDayOfMonth());
            calendarDay.setCurrentMonth(true);

            // その日に表示する予定一覧
            List<CalendarEvent> dailyEvents = new ArrayList<>();

            for (CalendarEvent event : events) {

                // 日時が設定されていない予定は除外
                if (event.getEventDate() == null) {
                    continue;
                }

                // Date型をLocalDateTime型に変換
                LocalDateTime eventDateTime = DateUtils.toLocalDateTime(event.getEventDate());

                // 予定の日付
                LocalDate eventDate = eventDateTime.toLocalDate();

                // ==============================
                // 面談・面接予定
                // ==============================

                if ("INTERVIEW".equals(event.getEventType())) {

                    // 開始時刻の時・分を取得
                    int hour = eventDateTime.getHour();
                    int minute = eventDateTime.getMinute();

                    // 0:00～2:59は前日の24:00～26:59として扱う
                    if (hour < NEXT_DAY_BOUNDARY_HOUR) {

                        eventDate = eventDate.minusDays(1);
                        hour += 24;
                    }

                    // 表示対象の日付でなければ除外
                    if (!date.equals(eventDate)) {
                        continue;
                    }

                    // 時間軸の表示範囲外の予定は除外
                    if (hour < WEEK_START_HOUR
                            || hour >= WEEK_END_HOUR) {

                        continue;
                    }

                    // 7:00からの経過分数を計算
                    int startMinutes = (hour - WEEK_START_HOUR) * 60 + minute;

                    // 時間軸全体の長さ（1200分）
                    int totalMinutes = (WEEK_END_HOUR - WEEK_START_HOUR) * 60;

                    // 27:00を超えないように表示時間を調整
                    int durationMinutes = Math.min(
                            DEFAULT_DURATION_MINUTES,
                            totalMinutes - startMinutes);

                    // カレンダー表示用の情報を設定
                    event.setDisplayTime(
                            String.format("%02d:%02d", hour, minute));

                    event.setStartMinutes(startMinutes);
                    event.setDurationMinutes(durationMinutes);

                    dailyEvents.add(event);

                } else {

                    // ==============================
                    // 終日予定
                    // 書類提出予定・提出期限
                    // 返信予定・返信期限
                    // ==============================

                    // 終日予定は登録された日付に表示する
                    // 深夜帯の日付調整は行わない
                    if (date.equals(eventDate)) {
                        dailyEvents.add(event);
                    }
                }
            }

            // 予定を開始位置の昇順に並び替える
            dailyEvents.sort(
                    Comparator.comparingInt(
                            CalendarEvent::getStartMinutes));

            calendarDay.setEvents(dailyEvents);

            calendarDays.add(calendarDay);
        }

        return calendarDays;
    }

    /**
     * カレンダー表示用の予定情報を生成する。
     *
     * @param eventType 予定の種類
     * @param title     予定のタイトル
     * @param eventDate 予定日時
     * @param company   関連企業情報
     * @param sourceId  元情報のID
     * @return カレンダー表示用の予定情報
     */
    private CalendarEvent createEvent(
            String eventType,
            String title,
            Date eventDate,
            CompanyListItem company,
            String sourceId) {

        CalendarEvent event = new CalendarEvent();

        event.setEventType(eventType);
        event.setTitle(title);
        event.setEventDate(eventDate);
        event.setCompanyId(company.getId());
        event.setCompanyName(company.getCompanyName());
        event.setSourceId(sourceId);

        return event;
    }
}
