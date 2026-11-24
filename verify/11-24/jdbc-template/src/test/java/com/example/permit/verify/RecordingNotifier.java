package com.example.permit.verify;

import com.example.permit.review.NotifyException;
import com.example.permit.review.ReviewNotifier;

/** テスト用の通知。failNext を true にすると、次の1回だけ NotifyException（検査例外）を投げる。 */
public class RecordingNotifier implements ReviewNotifier {

    private boolean failNext;

    public void failNext() {
        this.failNext = true;
    }

    public void reset() {
        this.failNext = false;
    }

    @Override
    public void notifyChanged(int scheduleId, String status) throws NotifyException {
        if (failNext) {
            failNext = false;
            throw new NotifyException("通知に失敗: " + scheduleId);
        }
    }
}
