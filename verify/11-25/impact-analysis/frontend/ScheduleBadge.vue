<!-- 画面側（別会社の担当）の例。この verify ではビルドしない。影響範囲の洗い出しの例として置いている -->
<template>
  <span :class="badgeClass">{{ schedule.statusLabel }}</span>
</template>

<script>
export default {
  name: 'ScheduleBadge',
  props: {
    schedule: { type: Object, required: true }
  },
  computed: {
    badgeClass() {
      return {
        'badge-confirmed': this.schedule.status === 'CONFIRMED',
        'badge-done': this.schedule.status === 'DONE'
      }
    },
    canConfirm() {
      return this.schedule.status === 'PLANNED'
    }
  }
}
</script>
