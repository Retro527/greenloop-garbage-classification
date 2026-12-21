<script setup>
import Icon from './Icon.vue'
defineProps({
  icon: { type: String, default: 'leaf' },
  title: { type: String, default: '这里还是空的' },
  text: { type: String, default: '去完成一次操作，让这里热闹起来。' }
})
</script>

<template>
  <div class="empty-state">
    <div class="empty-icon"><Icon :name="icon" :size="30" /></div>
    <h4>{{ title }}</h4>
    <p>{{ text }}</p>
    <slot />
  </div>
</template>
