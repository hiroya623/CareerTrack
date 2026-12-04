package com.careertrack.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.careertrack.constant.ApplicationStatus;
import com.careertrack.dto.ApplicationListItem;
import com.careertrack.dto.CompanyListItem;
import com.careertrack.dto.TaskListItem;
import com.careertrack.model.Document;
import com.careertrack.model.Interview;
import com.careertrack.model.Reply;
import com.careertrack.util.DateUtils;

/**
 * タスク一覧に表示する情報を取得・集約するServiceクラス。
 *
 * 各企業に登録されている以下の情報を取得する。
 *
 * ・応募・選考情報
 * ・提出書類情報
 * ・面談・面接情報
 * ・返信情報
 *
 * タスク専用のデータはFirestoreに保存しない。
 * 既存の登録情報から画面表示用のDTOを生成する。
 */
@Service
public class TaskService {

    private final CompanyService companyService;
    private final ApplicationService applicationService;
    private final DocumentService documentService;
    private final InterviewService interviewService;
    private final ReplyService replyService;

    /**
     * コンストラクタ
     */
    public TaskService(
            CompanyService companyService,
            ApplicationService applicationService,
            DocumentService documentService,
            InterviewService interviewService,
            ReplyService replyService) {

        this.companyService = companyService;
        this.applicationService = applicationService;
        this.documentService = documentService;
        this.interviewService = interviewService;
        this.replyService = replyService;
    }

    /**
     * ログインユーザーのタスク情報をすべて取得する。
     *
     * @param userId ログインユーザーID
     * @return タスク一覧
     */
    public List<TaskListItem> findAll(String userId) {

        // タスク一覧を格納するリスト
        List<TaskListItem> tasks = new ArrayList<>();

        // 本日の日付を取得
        LocalDate today = LocalDate.now();

        // ログインユーザーの企業一覧を取得
        List<CompanyListItem> companies = companyService.findAll(userId);

        // 企業ごとにタスク情報を取得する
        for (CompanyListItem company : companies) {

            // 応募・選考情報および返信情報
            addApplicationTasks(userId, company, tasks, today);

            // 提出書類情報
            addDocumentTasks(userId, company, tasks, today);

            // 面談・面接情報
            addInterviewTasks(userId, company, tasks, today);
        }

        // タスクを対応優先順位順に並び替える
        sortTasks(tasks, today);

        return tasks;
    }

    /**
     * 応募・選考情報および関連する返信情報を
     * タスク一覧に追加する。
     *
     * 応募・選考タスクでは採用・不採用・辞退を表示対象外とする。
     * 返信タスクは応募・選考状況に関係なく取得する。
     */
    private void addApplicationTasks(
            String userId,
            CompanyListItem company,
            List<TaskListItem> tasks,
            LocalDate today) {

        // 指定企業の応募情報を取得
        List<ApplicationListItem> applications = applicationService.findByCompanyId(
                userId,
                company.getId());

        for (ApplicationListItem application : applications) {

            // 応募・選考状況に関係なく返信タスクを追加する
            addReplyTasks(userId, company, application, tasks, today);

            String status = application.getStatus();

            // 選考状況に応じた表示名を取得
            String title = getApplicationTitle(status);

            // 表示対象外の応募情報は除外する
            if (title == null) {
                continue;
            }

            // 求人名が登録されている場合は表示名に追加する
            if (StringUtils.hasText(application.getJobTitle())) {

                title += "（" + application.getJobTitle() + "）";
            }

            // タスク一覧表示用DTOを生成
            TaskListItem task = createTask(
                    application.getId(),
                    "APPLICATION",
                    company);

            task.setTitle(title);
            task.setJobTitle(application.getJobTitle());
            task.setStatus(status);

            // 応募・選考情報には対応予定日・期限日がないため、
            // 日付は設定しない。

            tasks.add(task);
        }
    }

    /**
     * 要返信の返信情報をタスク一覧に追加する。
     *
     * 1つの返信情報につき1件のタスクを生成する。
     * 応募・選考状況に関係なく、要返信の情報を表示する。
     *
     * @param userId      ログインユーザーID
     * @param company     関連企業情報
     * @param application 関連応募情報
     * @param tasks       タスク一覧
     * @param today       本日の日付
     */
    private void addReplyTasks(
            String userId,
            CompanyListItem company,
            ApplicationListItem application,
            List<TaskListItem> tasks,
            LocalDate today) {

        // 指定された応募情報に紐付く返信情報を取得
        List<Reply> replies = replyService.findAll(
                userId,
                application.getId());

        for (Reply reply : replies) {

            // 要返信の情報のみ表示する
            if (!"PENDING".equals(reply.getReplyStatus())) {
                continue;
            }

            // 返信予定日と返信期限日を取得
            Date plannedDate = reply.getPlannedReplyDate();
            Date deadlineDate = reply.getDeadlineDate();

            // タスク一覧表示用DTOを生成
            TaskListItem task = createTask(
                    reply.getId(),
                    "REPLY",
                    company);

            task.setTitle(reply.getReplyTitle());
            task.setJobTitle(application.getJobTitle());
            task.setStatus(reply.getReplyStatus());

            // 予定日・期限日と超過状態を設定する
            setTaskDates(
                    task,
                    plannedDate,
                    deadlineDate,
                    today);

            // タスク一覧に追加
            tasks.add(task);
        }
    }

    /**
     * 未提出の書類情報をタスク一覧に追加する。
     *
     * 1つの書類につき1件のタスクを生成する。
     */
    private void addDocumentTasks(
            String userId,
            CompanyListItem company,
            List<TaskListItem> tasks,
            LocalDate today) {

        // 指定企業の書類情報を取得
        List<Document> documents = documentService.findAll(
                userId,
                company.getId());

        for (Document document : documents) {

            // 未提出の書類のみ表示する
            if (!"NOT_SUBMITTED".equals(
                    document.getSubmissionStatus())) {

                continue;
            }

            // 提出予定日と提出期限日を取得
            Date plannedDate = document.getPlannedSubmissionDate();

            Date deadlineDate = document.getDeadlineDate();

            // タスク一覧表示用DTOを生成
            TaskListItem task = createTask(
                    document.getId(),
                    "DOCUMENT",
                    company);

            task.setTitle(
                    document.getDocumentName() + "の提出");

            task.setStatus(document.getSubmissionStatus());

            // 予定日・期限日と超過状態を設定する
            setTaskDates(
                    task,
                    plannedDate,
                    deadlineDate,
                    today);

            tasks.add(task);
        }
    }

    /**
     * 本日以降の面談・面接情報をタスク一覧に追加する。
     *
     * 昨日以前の面談・面接は表示対象外とする。
     */
    private void addInterviewTasks(
            String userId,
            CompanyListItem company,
            List<TaskListItem> tasks,
            LocalDate today) {

        // 指定企業の面談・面接情報を取得
        List<Interview> interviews = interviewService.findAll(
                userId,
                company.getId());

        for (Interview interview : interviews) {

            // 面談・面接予定日時を取得
            Date interviewDateTime = interview.getInterviewDateTime();

            // 日時が設定されていない場合は除外
            if (interviewDateTime == null) {
                continue;
            }

            // 昨日以前の面談・面接は除外
            if (isOverdue(interviewDateTime, today)) {
                continue;
            }

            // タスク一覧表示用DTOを生成
            TaskListItem task = createTask(
                    interview.getId(),
                    "INTERVIEW",
                    company);

            // 対面・オンラインの実施形式を設定
            task.setStatus(interview.getInterviewFormat());

            // 面談・面接の実施予定日時を設定
            task.setPlannedDate(interviewDateTime);

            tasks.add(task);
        }
    }

    /**
     * 応募・選考状況に応じたタスクの表示名を取得する。
     *
     * 表示対象外の場合はnullを返す。
     */
    private String getApplicationTitle(String status) {

        if (status == null) {
            return null;
        }

        return switch (status) {

            case ApplicationStatus.INTERESTED -> "応募検討";

            case ApplicationStatus.SCOUT -> "スカウト対応";

            case ApplicationStatus.CASUAL_INTERVIEW -> "カジュアル面談選考状況";

            case ApplicationStatus.DOCUMENTS -> "書類選考状況";

            case ApplicationStatus.INTERVIEW -> "面接選考状況";

            default -> null;
        };
    }

    /**
     * タスク一覧を対応優先順位順に並び替える。
     *
     * 1. 期限超過
     * 2. 予定日超過
     * 3. 本日の予定・期限
     * 4. 今後の予定・期限
     * 5. 日付未設定
     */
    private void sortTasks(
            List<TaskListItem> tasks,
            LocalDate today) {

        tasks.sort(
                Comparator
                        .comparingInt(
                                (TaskListItem task) -> getPriorityOrder(task, today))

                        // 同じ優先順位の場合は日付順
                        .thenComparing(
                                this::getSortDate,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()))

                        // 同じ日付の場合は企業名順
                        .thenComparing(
                                TaskListItem::getCompanyName,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder()))

                        // 同じ企業の場合はタイトル順
                        .thenComparing(
                                TaskListItem::getTitle,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder())));
    }

    /**
     * タスクの表示優先順位を取得する。
     *
     * 数値が小さいほど優先順位が高い。
     */
    private int getPriorityOrder(
            TaskListItem task,
            LocalDate today) {

        // 期限超過
        if (task.isDeadlineOverdue()) {
            return 0;
        }

        // 予定日超過
        if (task.isPlannedDateOverdue()) {
            return 1;
        }

        // 並び替えに使用する日付を取得
        Date sortDate = getSortDate(task);

        // 日付未設定
        if (sortDate == null) {
            return 4;
        }

        // 本日の予定・期限
        if (DateUtils.toLocalDate(sortDate).equals(today)) {
            return 2;
        }

        // 今後の予定・期限
        return 3;
    }

    /**
     * 並び替えに使用する日付を取得する。
     *
     * 期限超過の場合は期限日を使用する。
     * それ以外の場合は予定日と期限日のうち早い方を使用する。
     */
    private Date getSortDate(TaskListItem task) {

        Date plannedDate = task.getPlannedDate();
        Date deadlineDate = task.getDeadlineDate();

        // 期限超過の場合は期限日を優先する
        if (task.isDeadlineOverdue()) {
            return deadlineDate;
        }

        // 予定日が未設定の場合
        if (plannedDate == null) {
            return deadlineDate;
        }

        // 期限日が未設定の場合
        if (deadlineDate == null) {
            return plannedDate;
        }

        // 両方設定されている場合は早い方を返す
        return plannedDate.before(deadlineDate)
                ? plannedDate
                : deadlineDate;
    }

    /**
     * タスク一覧表示用DTOの基本情報を生成する。
     *
     * @param sourceId 元情報のID
     * @param taskType タスクの種類
     * @param company  関連企業情報
     * @return 基本情報を設定したタスクDTO
     */
    private TaskListItem createTask(
            String sourceId,
            String taskType,
            CompanyListItem company) {

        TaskListItem task = new TaskListItem();

        task.setSourceId(sourceId);
        task.setTaskType(taskType);
        task.setCompanyId(company.getId());
        task.setCompanyName(company.getCompanyName());

        return task;
    }

    /**
     * タスクの予定日・期限日と超過状態を設定する。
     *
     * @param task         設定対象のタスク
     * @param plannedDate  予定日
     * @param deadlineDate 期限日
     * @param today        本日の日付
     */
    private void setTaskDates(
            TaskListItem task,
            Date plannedDate,
            Date deadlineDate,
            LocalDate today) {

        task.setPlannedDate(plannedDate);
        task.setDeadlineDate(deadlineDate);

        task.setDeadlineOverdue(
                isOverdue(deadlineDate, today));

        task.setPlannedDateOverdue(
                isOverdue(plannedDate, today));
    }

    /**
     * 指定された日付が基準日を超過しているか判定する。
     *
     * @param date  判定対象の日付
     * @param today 基準日
     * @return 日付を超過している場合はtrue
     */
    private boolean isOverdue(
            Date date,
            LocalDate today) {

        return DateUtils.isOverdue(
                DateUtils.toLocalDate(date),
                today);
    }
}
