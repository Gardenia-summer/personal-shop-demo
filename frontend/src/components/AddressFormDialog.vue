<template>
  <el-dialog
    :model-value="modelValue"
    :title="address ? '编辑收货地址' : '新增收货地址'"
    width="min(92vw, 620px)"
    :close-on-click-modal="false"
    :close-on-press-escape="!submitting"
    :show-close="!submitting"
    @close="close"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <div class="address-form-grid">
        <el-form-item label="收货人" prop="receiverName">
          <el-input v-model="form.receiverName" maxlength="50" />
        </el-form-item>
        <el-form-item label="手机号" prop="receiverPhone">
          <el-input v-model="form.receiverPhone" maxlength="20" />
        </el-form-item>
        <el-form-item label="省份" prop="province">
          <el-input v-model="form.province" maxlength="50" />
        </el-form-item>
        <el-form-item label="城市" prop="city">
          <el-input v-model="form.city" maxlength="50" />
        </el-form-item>
        <el-form-item label="区县" prop="district">
          <el-input v-model="form.district" maxlength="50" />
        </el-form-item>
        <el-form-item class="field-wide" label="详细地址" prop="detailAddress">
          <el-input
            v-model="form.detailAddress"
            maxlength="255"
            :rows="3"
            type="textarea"
          />
        </el-form-item>
        <el-form-item class="field-wide">
          <el-checkbox v-model="form.isDefault">设为默认地址</el-checkbox>
        </el-form-item>
      </div>
    </el-form>

    <template #footer>
      <el-button :disabled="submitting" @click="close">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">保存地址</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { type FormInstance, type FormRules } from 'element-plus'

import type { Address, AddressRequest } from '@/api/addresses'

const props = withDefaults(defineProps<{
  modelValue: boolean
  address?: Address | null
  submitting?: boolean
}>(), {
  address: null,
  submitting: false
})

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  submit: [payload: AddressRequest]
}>()

const formRef = ref<FormInstance>()
const form = reactive<AddressRequest>({
  receiverName: '',
  receiverPhone: '',
  province: '',
  city: '',
  district: '',
  detailAddress: '',
  isDefault: false
})

const rules: FormRules<AddressRequest> = {
  receiverName: [{ required: true, message: '请输入收货人姓名', trigger: 'blur' }],
  receiverPhone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { min: 5, max: 20, message: '手机号长度必须为 5-20 个字符', trigger: 'blur' }
  ],
  province: [{ required: true, message: '请输入省份', trigger: 'blur' }],
  city: [{ required: true, message: '请输入城市', trigger: 'blur' }],
  district: [{ required: true, message: '请输入区县', trigger: 'blur' }],
  detailAddress: [{ required: true, message: '请输入详细地址', trigger: 'blur' }]
}

watch(
  () => [props.modelValue, props.address] as const,
  ([visible, address]) => {
    if (!visible) {
      return
    }
    form.receiverName = address?.receiverName || ''
    form.receiverPhone = address?.receiverPhone || ''
    form.province = address?.province || ''
    form.city = address?.city || ''
    form.district = address?.district || ''
    form.detailAddress = address?.detailAddress || ''
    form.isDefault = address?.isDefault || false
    formRef.value?.clearValidate()
  },
  { immediate: true }
)

const close = () => {
  if (!props.submitting) {
    emit('update:modelValue', false)
  }
}

const submit = async () => {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  emit('submit', {
    receiverName: form.receiverName.trim(),
    receiverPhone: form.receiverPhone.trim(),
    province: form.province.trim(),
    city: form.city.trim(),
    district: form.district.trim(),
    detailAddress: form.detailAddress.trim(),
    isDefault: Boolean(form.isDefault)
  })
}
</script>

<style scoped>
.address-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

.address-form-grid > * {
  min-width: 0;
}

.field-wide {
  grid-column: 1 / -1;
}

@media (max-width: 560px) {
  .address-form-grid {
    grid-template-columns: 1fr;
  }

  .field-wide {
    grid-column: auto;
  }
}
</style>
