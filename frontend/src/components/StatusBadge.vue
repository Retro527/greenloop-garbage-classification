<script setup>
import { statusClass, statusText } from '../format'
defineProps({ status: { type: String, required: true } })
</script>

<template>
  <span class="badge" :class="`badge-${statusClass(status)}`">
    <i class="badge-dot" />
    {{ statusText(status) }}
  </span>
</template>
