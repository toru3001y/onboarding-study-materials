package com.example.permit.review;

/** 状態が変わったことを外部に知らせる。実装はテストの設定クラスで用意する。 */
public interface ReviewNotifier {

    void notifyChanged(int scheduleId, String status) throws NotifyException;
}
