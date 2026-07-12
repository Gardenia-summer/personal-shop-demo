<template>
  <div class="product-image" :class="{ compact }">
    <div class="image-fallback">
      <ImageIcon :size="compact ? 20 : 32" aria-hidden="true" />
    </div>
    <img
      v-if="src && !failed"
      :src="src"
      :alt="alt"
      :class="{ loaded }"
      @load="loaded = true"
      @error="failed = true"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { Image as ImageIcon } from '@lucide/vue'

const props = withDefaults(defineProps<{
  src?: string | null
  alt: string
  compact?: boolean
}>(), {
  src: null,
  compact: false
})

const loaded = ref(false)
const failed = ref(false)

watch(
  () => props.src,
  () => {
    loaded.value = false
    failed.value = false
  }
)
</script>

<style scoped>
.product-image,
.image-fallback {
  width: 100%;
  height: 100%;
}

.product-image {
  position: relative;
  overflow: hidden;
  color: #7b8493;
  background: #eef1f5;
}

.product-image img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.product-image img.loaded {
  opacity: 1;
}

.image-fallback {
  display: grid;
  place-items: center;
}

.compact {
  width: 52px;
  height: 52px;
  border-radius: 6px;
}
</style>
