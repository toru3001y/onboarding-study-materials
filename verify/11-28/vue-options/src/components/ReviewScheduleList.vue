<template>
  <div class="review-schedule-list">
    <label>
      状態
      <select v-model="status">
        <option value="">すべて</option>
        <option value="SCHEDULED">予定</option>
        <option value="DONE">完了</option>
      </select>
    </label>
    <p v-if="loading">読み込み中…</p>
    <p v-else-if="errorMessage" class="error">{{ errorMessage }}</p>
    <table v-else>
      <tbody>
        <review-schedule-row
          v-for="schedule in schedules"
          :key="schedule.id"
          :schedule="schedule"
          @cancel="cancelSchedule"
        ></review-schedule-row>
      </tbody>
    </table>
    <p class="summary">週末の審査予定：{{ weekendCount }} 件</p>
  </div>
</template>

<script>
import { fetchReviewSchedules, cancelReviewSchedule } from '../api/reviewSchedules.js'
import ReviewScheduleRow from './ReviewScheduleRow.vue'

export default {
  name: 'ReviewScheduleList',
  components: { ReviewScheduleRow },
  data () {
    return {
      schedules: [],
      status: '',
      loading: false,
      errorMessage: ''
    }
  },
  computed: {
    weekendCount () {
      return this.schedules.filter(s => s.weekend).length
    }
  },
  watch: {
    status () {
      this.load()
    }
  },
  created () {
    this.load()
  },
  methods: {
    load () {
      this.loading = true
      this.errorMessage = ''
      return fetchReviewSchedules(this.status)
        .then(schedules => {
          this.schedules = schedules
        })
        .catch(e => {
          this.errorMessage = '審査予定を読み込めませんでした（' + e.message + '）'
        })
        .then(() => {
          this.loading = false
        })
    },
    cancelSchedule (id) {
      return cancelReviewSchedule(id).then(() => this.load())
    }
  }
}
</script>
