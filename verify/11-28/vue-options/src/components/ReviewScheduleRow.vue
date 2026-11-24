<template>
  <tr :class="{ weekend: schedule.weekend }">
    <td>{{ schedule.id }}</td>
    <td>{{ schedule.reviewDate }}</td>
    <td>{{ statusLabel }}</td>
    <td>
      <button type="button" :disabled="!cancellable" @click="onCancelClick">取り消す</button>
    </td>
  </tr>
</template>

<script>
export default {
  name: 'ReviewScheduleRow',
  props: {
    schedule: { type: Object, required: true }
  },
  computed: {
    statusLabel () {
      return this.schedule.status === 'DONE' ? '完了' : '予定'
    },
    cancellable () {
      return this.schedule.status === 'SCHEDULED'
    }
  },
  methods: {
    onCancelClick () {
      this.$emit('cancel', this.schedule.id)
    }
  }
}
</script>

<style scoped>
.weekend { background: #fff4e0; }
</style>
