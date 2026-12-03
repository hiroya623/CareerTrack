package com.careertrack.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import org.springframework.stereotype.Repository;

import com.careertrack.model.Reply;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QuerySnapshot;

/**
 * 応募情報ごとの返信情報をFirestoreで管理するRepositoryクラス。
 *
 * 企業や求人サイトからの連絡に対する返信状況、
 * 返信期限日、返信予定日などの管理情報を保存する。
 *
 * Firestore保存先：
 * users/{userId}/applications/{applicationId}/replies/{replyId}
 */
@Repository
public class ReplyRepository {

    /**
     * ユーザー情報を管理するコレクション名
     */
    private static final String USERS_COLLECTION_NAME = "users";

    /**
     * 応募情報を管理するコレクション名
     */
    private static final String APPLICATIONS_COLLECTION_NAME = "applications";

    /**
     * 返信情報を管理するコレクション名
     */
    private static final String COLLECTION_NAME = "replies";

    /**
     * Firestore接続オブジェクト
     */
    private final Firestore firestore;

    /**
     * Firestoreを受け取るコンストラクタ。
     *
     * @param firestore Firestore接続オブジェクト
     */
    public ReplyRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    /**
     * 指定された応募情報の返信コレクションを取得する。
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募ID
     * @return 返信情報コレクション
     */
    private CollectionReference getCollection(
            String userId,
            String applicationId) {

        return firestore.collection(USERS_COLLECTION_NAME)
                .document(userId)
                .collection(APPLICATIONS_COLLECTION_NAME)
                .document(applicationId)
                .collection(COLLECTION_NAME);
    }

    /**
     * 返信情報をFirestoreに新規登録または更新する。
     *
     * replyIdが未指定の場合はUUIDで新しいIDを発行する。
     * 指定されている場合は該当する返信情報を保存する。
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募ID
     * @param replyId       返信ID（新規登録の場合はnullまたは空）
     * @param reply         保存する返信情報
     * @return 保存した返信ID
     */
    public String save(
            String userId,
            String applicationId,
            String replyId,
            Reply reply) {

        try {

            // 新規登録の場合はUUIDでIDを発行する
            if (replyId == null || replyId.isBlank()) {
                replyId = UUID.randomUUID().toString();
            }

            // FirestoreのドキュメントIDをModelに設定する
            reply.setId(replyId);

            // 返信情報をFirestoreに保存する
            getCollection(userId, applicationId)
                    .document(replyId)
                    .set(reply)
                    .get();

            return replyId;

        } catch (InterruptedException e) {
            // 割り込み状態を復元する
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "返信情報の保存中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "返信情報の保存に失敗しました。", e);
        }
    }

    /**
     * 返信IDを指定して返信情報を1件取得する。
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募ID
     * @param replyId       返信ID
     * @return 返信情報。存在しない場合はnull
     */
    public Reply findById(
            String userId,
            String applicationId,
            String replyId) {

        try {

            DocumentSnapshot snapshot = getCollection(userId, applicationId)
                    .document(replyId)
                    .get()
                    .get();

            if (!snapshot.exists()) {
                return null;
            }

            // Firestoreのデータを返信情報モデルに変換する
            return toReply(snapshot);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "返信情報の取得中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "返信情報の取得に失敗しました。", e);
        }
    }

    /**
     * 指定された応募情報の返信情報をすべて取得する。
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募ID
     * @return 返信情報一覧
     */
    public List<Reply> findAll(
            String userId,
            String applicationId) {

        try {
            QuerySnapshot querySnapshot = getCollection(userId, applicationId)
                    .get()
                    .get();

            List<Reply> replies = new ArrayList<>();

            // Firestoreの各ドキュメントを返信情報モデルに変換する
            for (DocumentSnapshot snapshot : querySnapshot.getDocuments()) {

                Reply reply = toReply(snapshot);

                if (reply != null) {
                    replies.add(reply);
                }
            }

            return replies;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "返信情報一覧の取得中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "返信情報一覧の取得に失敗しました。", e);
        }
    }

    /**
     * 指定された応募情報の返信情報を削除する。
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募ID
     * @param replyId       返信ID
     */
    public void deleteById(
            String userId,
            String applicationId,
            String replyId) {

        try {

            getCollection(userId, applicationId)
                    .document(replyId)
                    .delete()
                    .get();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "返信情報の削除中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "返信情報の削除に失敗しました。", e);
        }
    }

    /**
     * 指定された応募情報の返信情報が存在するか確認する。
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募ID
     * @param replyId       返信ID
     * @return 存在する場合はtrue
     */
    public boolean existsById(
            String userId,
            String applicationId,
            String replyId) {

        try {

            return getCollection(userId, applicationId)
                    .document(replyId)
                    .get()
                    .get()
                    .exists();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "返信情報の存在確認中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "返信情報の存在確認に失敗しました。", e);
        }
    }

    /**
     * 指定された応募情報に返信情報が1件以上存在するか確認する。
     *
     * 応募情報の削除可否を判定する際に使用する。
     * 返信ステータスに関係なく、返信情報が存在する場合はtrueを返す。
     *
     * 存在確認のみを行うため、取得件数を1件に制限する。
     *
     * @param userId        ログインユーザーID
     * @param applicationId 応募ID
     * @return 返信情報が1件以上存在する場合はtrue
     */
    public boolean existsByApplicationId(
            String userId,
            String applicationId) {

        try {

            QuerySnapshot querySnapshot = getCollection(userId, applicationId)
                    .limit(1)
                    .get()
                    .get();

            return !querySnapshot.isEmpty();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "応募情報に紐付く返信情報の存在確認中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "応募情報に紐付く返信情報の存在確認に失敗しました。", e);
        }
    }

    /**
     * Firestoreのドキュメントを返信情報モデルに変換する。
     *
     * FirestoreのドキュメントIDもモデルに設定する。
     *
     * @param snapshot Firestoreのドキュメント
     * @return 返信情報。変換結果が存在しない場合はnull
     */
    private Reply toReply(DocumentSnapshot snapshot) {

        Reply reply = snapshot.toObject(Reply.class);

        if (reply != null) {
            reply.setId(snapshot.getId());
        }

        return reply;
    }
}