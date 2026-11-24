// 審査予定の API を呼ぶ関数。画面のコンポーネントは、この関数だけを通して API を呼ぶ。
// （現場の画面が fetch・axios のどちらを使っているかは未確認。ここでは fetch で書く）

export function fetchReviewSchedules (status) {
  const query = status ? '?status=' + encodeURIComponent(status) : ''
  return fetch('/api/review-schedules' + query).then(res => {
    if (!res.ok) {
      throw new Error('HTTP ' + res.status)
    }
    return res.json()
  })
}

export function cancelReviewSchedule (id) {
  return fetch('/api/review-schedules/' + id + '/cancel', { method: 'POST' }).then(res => {
    if (!res.ok) {
      throw new Error('HTTP ' + res.status)
    }
  })
}
