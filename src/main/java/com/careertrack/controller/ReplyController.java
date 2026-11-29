package com.careertrack.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.careertrack.model.Application;
import com.careertrack.model.Company;
import com.careertrack.model.Reply;
import com.careertrack.service.ApplicationService;
import com.careertrack.service.CompanyService;
import com.careertrack.service.ReplyService;
import com.careertrack.service.UserService;

/**
 * 応募情報ごとの返信情報を管理するControllerクラス。
 *
 * 返信情報の登録・編集・更新・削除を受け付ける。
 * ログインユーザーが管理する企業と応募情報のみを操作対象とする。
 */
@Controller
@RequestMapping("/companies/{companyId}/applications/{applicationId}/replies")
public class ReplyController {

    /**
     * 返信情報Service
     */
    private final ReplyService replyService;

    /**
     * 応募情報Service
     */
    private final ApplicationService applicationService;

    /**
     * 企業情報Service
     */
    private final CompanyService companyService;

    /**
     * ユーザー情報Service
     */
    private final UserService userService;

    /**
     * コンストラクタ。
     *
     * @param replyService       返信情報Service
     * @param applicationService 応募情報Service
     * @param companyService     企業情報Service
     * @param userService        ユーザー情報Service
     */
    public ReplyController(
            ReplyService replyService,
            ApplicationService applicationService,
            CompanyService companyService,
            UserService userService) {

        this.replyService = replyService;
        this.applicationService = applicationService;
        this.companyService = companyService;
        this.userService = userService;
    }

    /**
     * フォームから受け取る返信情報の項目を制限する。
     *
     * IDや登録日時、更新日時などが外部から
     * 書き換えられることを防止する。
     *
     * @param binder データバインダー
     */
    @InitBinder("reply")
    public void initBinder(WebDataBinder binder) {

        binder.setAllowedFields(
                "replyTitle",
                "replyStatus",
                "receivedDate",
                "deadlineDate",
                "plannedReplyDate",
                "repliedDate",
                "memo");
    }

    /**
     * 返信情報登録画面を表示する。
     *
     * @param companyId          企業ID
     * @param applicationId      応募ID
     * @param authentication     ログインユーザー情報
     * @param model              画面表示用データ
     * @param redirectAttributes リダイレクト時のメッセージ
     * @return 返信情報登録画面
     */
    @GetMapping("/register")
    public String registerForm(
            @PathVariable String companyId,
            @PathVariable String applicationId,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String userId = userService.findUserIdByEmail(
                authentication.getName());

        try {

            // 企業情報と応募情報の関連性を確認する
            prepareFormModel(
                    userId,
                    companyId,
                    applicationId,
                    model);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());

            return "redirect:/companies";
        }

        // 新規登録用の返信情報を作成する
        Reply reply = new Reply();

        // 返信状況の初期値を要返信とする
        reply.setReplyStatus("PENDING");

        model.addAttribute("reply", reply);

        return "reply-register";
    }

    /**
     * 返信情報を新規登録する。
     *
     * @param companyId          企業ID
     * @param applicationId      応募ID
     * @param reply              登録する返信情報
     * @param bindingResult      入力内容の変換結果
     * @param authentication     ログインユーザー情報
     * @param model              画面表示用データ
     * @param redirectAttributes リダイレクト時のメッセージ
     * @return 登録結果に応じた画面
     */
    @PostMapping("/register")
    public String register(
            @PathVariable String companyId,
            @PathVariable String applicationId,
            @ModelAttribute("reply") Reply reply,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String userId = userService.findUserIdByEmail(
                authentication.getName());

        try {

            // 企業情報と応募情報の関連性を確認する
            prepareFormModel(
                    userId,
                    companyId,
                    applicationId,
                    model);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());

            return "redirect:/companies";
        }

        // 日付などの型変換エラーを確認する
        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "errorMessage",
                    "入力内容が正しくありません。日付などを確認してください。");

            return "reply-register";
        }

        try {

            // 返信情報を登録する
            replyService.register(
                    userId,
                    applicationId,
                    reply);

            // 登録成功メッセージを設定する
            addReplyMessage(
                    redirectAttributes,
                    applicationId,
                    "replySuccessMessage",
                    "返信情報を登録しました。");

            return "redirect:/companies/" + companyId;

        } catch (IllegalArgumentException e) {

            // 入力エラーの場合は登録画面に戻す
            model.addAttribute(
                    "errorMessage",
                    e.getMessage());

            return "reply-register";
        }
    }

    /**
     * 返信情報編集画面を表示する。
     *
     * @param companyId          企業ID
     * @param applicationId      応募ID
     * @param replyId            返信ID
     * @param authentication     ログインユーザー情報
     * @param model              画面表示用データ
     * @param redirectAttributes リダイレクト時のメッセージ
     * @return 返信情報編集画面
     */
    @GetMapping("/{replyId}/edit")
    public String editForm(
            @PathVariable String companyId,
            @PathVariable String applicationId,
            @PathVariable String replyId,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String userId = userService.findUserIdByEmail(
                authentication.getName());

        try {

            // 企業情報と応募情報の関連性を確認する
            prepareFormModel(
                    userId,
                    companyId,
                    applicationId,
                    model);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());

            return "redirect:/companies";
        }

        try {

            // 編集対象の返信情報を取得する
            Reply reply = replyService.findById(
                    userId,
                    applicationId,
                    replyId);

            model.addAttribute("reply", reply);
            model.addAttribute("replyId", replyId);

            return "reply-edit";

        } catch (IllegalArgumentException e) {

            addReplyMessage(
                    redirectAttributes,
                    applicationId,
                    "replyErrorMessage",
                    e.getMessage());

            return "redirect:/companies/" + companyId;
        }
    }

    /**
     * 返信情報を更新する。
     *
     * @param companyId          企業ID
     * @param applicationId      応募ID
     * @param replyId            返信ID
     * @param reply              更新する返信情報
     * @param bindingResult      入力内容の変換結果
     * @param authentication     ログインユーザー情報
     * @param model              画面表示用データ
     * @param redirectAttributes リダイレクト時のメッセージ
     * @return 更新結果に応じた画面
     */
    @PostMapping("/{replyId}/edit")
    public String update(
            @PathVariable String companyId,
            @PathVariable String applicationId,
            @PathVariable String replyId,
            @ModelAttribute("reply") Reply reply,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String userId = userService.findUserIdByEmail(
                authentication.getName());

        try {

            // 企業情報と応募情報の関連性を確認する
            prepareFormModel(
                    userId,
                    companyId,
                    applicationId,
                    model);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());

            return "redirect:/companies";
        }

        try {

            // 更新対象の返信情報が存在することを確認する
            replyService.findById(
                    userId,
                    applicationId,
                    replyId);

        } catch (IllegalArgumentException e) {

            addReplyMessage(
                    redirectAttributes,
                    applicationId,
                    "replyErrorMessage",
                    e.getMessage());

            return "redirect:/companies/" + companyId;
        }

        model.addAttribute("replyId", replyId);

        // 日付などの型変換エラーを確認する
        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "errorMessage",
                    "入力内容が正しくありません。日付などを確認してください。");

            return "reply-edit";
        }

        try {

            // 返信情報を更新する
            replyService.update(
                    userId,
                    applicationId,
                    replyId,
                    reply);

            // 更新成功メッセージを設定する
            addReplyMessage(
                    redirectAttributes,
                    applicationId,
                    "replySuccessMessage",
                    "返信情報を更新しました。");

            return "redirect:/companies/" + companyId;

        } catch (IllegalArgumentException e) {

            // 入力エラーの場合は編集画面に戻す
            model.addAttribute(
                    "errorMessage",
                    e.getMessage());

            return "reply-edit";
        }
    }

    /**
     * 返信情報を削除する。
     *
     * @param companyId          企業ID
     * @param applicationId      応募ID
     * @param replyId            返信ID
     * @param authentication     ログインユーザー情報
     * @param redirectAttributes リダイレクト時のメッセージ
     * @return 企業詳細画面
     */
    @PostMapping("/{replyId}/delete")
    public String delete(
            @PathVariable String companyId,
            @PathVariable String applicationId,
            @PathVariable String replyId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String userId = userService.findUserIdByEmail(
                authentication.getName());

        try {

            // 企業情報と応募情報の関連性を確認する
            validateApplication(
                    userId,
                    companyId,
                    applicationId);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());

            return "redirect:/companies";
        }

        try {

            // 返信情報を削除する
            replyService.delete(
                    userId,
                    applicationId,
                    replyId);

            addReplyMessage(
                    redirectAttributes,
                    applicationId,
                    "replySuccessMessage",
                    "返信情報を削除しました。");

        } catch (IllegalArgumentException e) {

            addReplyMessage(
                    redirectAttributes,
                    applicationId,
                    "replyErrorMessage",
                    e.getMessage());
        }

        return "redirect:/companies/" + companyId;
    }

    /**
     * 企業情報と応募情報の関連性を確認する。
     *
     * ログインユーザーが管理する企業と応募情報であり、
     * 応募情報が指定された企業に属していることを確認する。
     *
     * @param userId        ログインユーザーID
     * @param companyId     企業ID
     * @param applicationId 応募ID
     * @return 確認済みの応募情報
     */
    private Application validateApplication(
            String userId,
            String companyId,
            String applicationId) {

        if (userId == null
                || userId.isBlank()
                || userId.contains("/")) {

            throw new IllegalArgumentException(
                    "ユーザー情報が見つかりません。");
        }

        if (companyId == null
                || companyId.isBlank()
                || companyId.contains("/")
                || applicationId == null
                || applicationId.isBlank()
                || applicationId.contains("/")) {

            throw new IllegalArgumentException(
                    "企業IDまたは応募IDの指定が正しくありません。");
        }

        // ログインユーザーの企業情報を取得する
        Company company = companyService.findById(
                userId,
                companyId);

        if (company == null) {

            throw new IllegalArgumentException(
                    "指定された企業情報が見つかりません。");
        }

        // ログインユーザーの応募情報を取得する
        Application application = applicationService.findById(
                userId,
                applicationId);

        // 応募情報が指定企業に属しているか確認する
        if (application == null
                || !companyId.equals(application.getCompanyId())) {

            throw new IllegalArgumentException(
                    "指定された応募情報が見つかりません。");
        }

        return application;
    }

    /**
     * 登録・編集画面に必要な共通情報を設定する。
     *
     * @param userId        ログインユーザーID
     * @param companyId     企業ID
     * @param applicationId 応募ID
     * @param model         画面表示用データ
     */
    private void prepareFormModel(
            String userId,
            String companyId,
            String applicationId,
            Model model) {

        // 企業情報と応募情報の関連性を確認する
        Application application = validateApplication(
                userId,
                companyId,
                applicationId);

        Company company = companyService.findById(
                userId,
                companyId);

        if (company == null) {

            throw new IllegalArgumentException(
                    "指定された企業情報が見つかりません。");
        }

        // 画面表示に必要な情報を設定する
        model.addAttribute("company", company);
        model.addAttribute("companyId", companyId);
        model.addAttribute("applicationInfo", application);
        model.addAttribute("applicationId", applicationId);
        model.addAttribute("statuses", getStatuses());
    }

    /**
     * 返信管理専用のメッセージを設定する。
     *
     * 応募IDを一緒に設定することで、
     * 操作対象の応募カード内にのみメッセージを表示する。
     *
     * @param redirectAttributes リダイレクト時のメッセージ
     * @param applicationId      応募ID
     * @param attributeName      メッセージの属性名
     * @param message            表示するメッセージ
     */
    private void addReplyMessage(
            RedirectAttributes redirectAttributes,
            String applicationId,
            String attributeName,
            String message) {

        redirectAttributes.addFlashAttribute(
                attributeName,
                message);

        redirectAttributes.addFlashAttribute(
                "replyMessageApplicationId",
                applicationId);
    }

    /**
     * 返信ステータスの選択肢を取得する。
     *
     * @return ステータスの内部値と画面表示名の一覧
     */
    private List<Map<String, String>> getStatuses() {

        return List.of(
                Map.of(
                        "value", "PENDING",
                        "label", "要返信"),
                Map.of(
                        "value", "REPLIED",
                        "label", "返信済み"),
                Map.of(
                        "value", "WAITING",
                        "label", "企業からの返信待ち"),
                Map.of(
                        "value", "NOT_REQUIRED",
                        "label", "返信不要"));
    }
}