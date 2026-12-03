package com.careertrack.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.springframework.stereotype.Repository;

import com.careertrack.model.Interview;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;

/**
 * 面談・面接情報をFirestoreで管理するRepositoryクラス。
 *
 * 企業ごとの面談・面接情報について、
 * 登録・取得・更新・削除を行う。
 *
 * Firestore保存先：
 * users/{userId}/companies/{companyId}/interviews/{interviewId}
 */
@Repository
public class InterviewRepository {

    /**
     * ユーザー情報を管理するコレクション名
     */
    private static final String USERS_COLLECTION_NAME = "users";

    /**
     * 企業情報を管理するコレクション名
     */
    private static final String COMPANIES_COLLECTION_NAME = "companies";

    /**
     * 面談・面接情報を管理するコレクション名
     */
    private static final String COLLECTION_NAME = "interviews";

    /**
     * Firestoreへの接続に使用するインスタンス
     */
    private final Firestore firestore;

    /**
     * コンストラクタ。
     *
     * @param firestore Firestoreインスタンス
     */
    public InterviewRepository(Firestore firestore) {
        this.firestore = firestore;
    }

    /**
     * 企業ごとの面談・面接情報コレクションを取得する。
     *
     * @param userId    ユーザーID
     * @param companyId 企業ID
     * @return 面談・面接情報コレクション
     */
    private CollectionReference getCollection(
            String userId,
            String companyId) {

        return firestore.collection(USERS_COLLECTION_NAME)
                .document(userId)
                .collection(COMPANIES_COLLECTION_NAME)
                .document(companyId)
                .collection(COLLECTION_NAME);
    }

    /**
     * 面談・面接情報を新規登録する。
     *
     * @param userId    ユーザーID
     * @param companyId 企業ID
     * @param interview 登録する面談・面接情報
     * @return 登録されたドキュメントID
     */
    public String save(String userId, String companyId, Interview interview) {

        try {
            DocumentReference documentReference = getCollection(userId, companyId)
                    .document();

            interview.setId(documentReference.getId());

            documentReference.set(interview).get();

            return documentReference.getId();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "面談・面接情報の登録中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "面談・面接情報の登録に失敗しました。", e);
        }
    }

    /**
     * 指定した企業の面談・面接情報をすべて取得する。
     *
     * @param userId    ユーザーID
     * @param companyId 企業ID
     * @return 面談・面接情報一覧
     */
    public List<Interview> findAll(String userId, String companyId) {

        try {
            List<Interview> interviews = new ArrayList<>();

            List<QueryDocumentSnapshot> documents = getCollection(userId, companyId)
                    .get()
                    .get()
                    .getDocuments();

            // Firestoreの各ドキュメントを面談・面接情報モデルに変換する
            for (QueryDocumentSnapshot document : documents) {

                Interview interview = toInterview(document);

                if (interview != null) {
                    interviews.add(interview);
                }
            }

            return interviews;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "面談・面接情報一覧の取得中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "面談・面接情報一覧の取得に失敗しました。", e);
        }
    }

    /**
     * 指定した面談・面接情報を取得する。
     *
     * @param userId      ユーザーID
     * @param companyId   企業ID
     * @param interviewId 面談・面接ID
     * @return 面談・面接情報。存在しない場合はnull
     */
    public Interview findById(String userId, String companyId, String interviewId) {

        try {
            DocumentSnapshot document = getCollection(userId, companyId)
                    .document(interviewId)
                    .get()
                    .get();

            if (!document.exists()) {
                return null;
            }

            return toInterview(document);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "面談・面接情報の取得中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "面談・面接情報の取得に失敗しました。", e);
        }
    }

    /**
     * 面談・面接情報を更新する。
     *
     * @param userId    ユーザーID
     * @param companyId 企業ID
     * @param interview 更新する面談・面接情報
     */
    public void update(String userId, String companyId, Interview interview) {

        try {
            getCollection(userId, companyId)
                    .document(interview.getId())
                    .set(interview)
                    .get();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "面談・面接情報の更新中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "面談・面接情報の更新に失敗しました。", e);
        }
    }

    /**
     * 面談・面接情報を削除する。
     *
     * @param userId      ユーザーID
     * @param companyId   企業ID
     * @param interviewId 面談・面接ID
     */
    public void delete(String userId, String companyId, String interviewId) {

        try {
            getCollection(userId, companyId)
                    .document(interviewId)
                    .delete()
                    .get();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "面談・面接情報の削除中に処理が中断されました。", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "面談・面接情報の削除に失敗しました。", e);
        }
    }

    /**
     * Firestoreのドキュメントを面談・面接情報モデルに変換する。
     *
     * FirestoreのドキュメントIDもモデルに設定する。
     *
     * @param snapshot Firestoreのドキュメント
     * @return 面談・面接情報。変換結果が存在しない場合はnull
     */
    private Interview toInterview(DocumentSnapshot snapshot) {

        Interview interview = snapshot.toObject(Interview.class);

        if (interview != null) {
            interview.setId(snapshot.getId());
        }

        return interview;
    }
}