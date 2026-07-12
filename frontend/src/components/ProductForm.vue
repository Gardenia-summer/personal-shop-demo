<template>
  <section class="product-form-panel">
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      size="large"
      @submit.prevent="submit"
    >
      <div class="product-form-grid">
        <el-form-item label="商品名称" prop="name">
          <el-input v-model="form.name" maxlength="150" show-word-limit />
        </el-form-item>

        <el-form-item label="商品分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类">
            <el-option
              v-for="category in categories"
              :key="category.id"
              :label="category.name"
              :value="category.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="商品价格" prop="price">
          <el-input-number
            v-model="form.price"
            :min="0"
            :precision="2"
            :step="10"
            controls-position="right"
          />
        </el-form-item>

        <el-form-item v-if="mode === 'create'" label="初始库存" prop="stock">
          <el-input-number
            v-model="form.stock"
            :min="0"
            :step="1"
            controls-position="right"
          />
        </el-form-item>

        <el-form-item label="排序值" prop="sort">
          <el-input-number
            v-model="form.sort"
            :min="0"
            :step="1"
            controls-position="right"
          />
        </el-form-item>

        <el-form-item class="form-field-wide" label="商品副标题" prop="subtitle">
          <el-input v-model="form.subtitle" maxlength="255" show-word-limit />
        </el-form-item>

        <el-form-item class="form-field-wide" label="商品图片 URL" prop="coverImage">
          <el-input v-model="form.coverImage" maxlength="255" placeholder="https://example.com/image.jpg" />
        </el-form-item>

        <div v-if="form.coverImage" class="form-field-wide cover-preview">
          <ProductImage :src="form.coverImage" :alt="form.name || '商品图片预览'" />
        </div>

        <el-form-item class="form-field-wide" label="商品描述" prop="description">
          <el-input
            v-model="form.description"
            maxlength="20000"
            :rows="7"
            type="textarea"
          />
        </el-form-item>
      </div>

      <div class="form-actions">
        <el-button @click="emit('cancel')">取消</el-button>
        <el-button type="primary" native-type="submit" :loading="submitting">
          <Save v-if="!submitting" :size="17" />
          {{ mode === 'create' ? '创建商品' : '保存修改' }}
        </el-button>
      </div>
    </el-form>
  </section>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { type FormInstance, type FormRules } from 'element-plus'
import { Save } from '@lucide/vue'

import ProductImage from '@/components/ProductImage.vue'
import type {
  Product,
  ProductCategory,
  ProductCreateRequest,
  ProductUpdateRequest
} from '@/api/products'

interface ProductFormModel {
  name: string
  subtitle: string
  description: string
  categoryId?: number
  price?: number
  stock: number
  coverImage: string
  sort: number
}

const props = withDefaults(defineProps<{
  mode: 'create' | 'edit'
  categories: ProductCategory[]
  initialProduct?: Product | null
  submitting?: boolean
}>(), {
  initialProduct: null,
  submitting: false
})

const emit = defineEmits<{
  create: [payload: ProductCreateRequest]
  update: [payload: ProductUpdateRequest]
  cancel: []
}>()

const formRef = ref<FormInstance>()
const form = reactive<ProductFormModel>({
  name: '',
  subtitle: '',
  description: '',
  categoryId: undefined,
  price: undefined,
  stock: 0,
  coverImage: '',
  sort: 0
})

const rules: FormRules<ProductFormModel> = {
  name: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择商品分类', trigger: 'change' }],
  price: [{ required: true, message: '请输入商品价格', trigger: 'change' }],
  stock: [{ required: true, message: '请输入商品库存', trigger: 'change' }]
}

watch(
  () => props.initialProduct,
  (product) => {
    if (!product) {
      return
    }
    form.name = product.name
    form.subtitle = product.subtitle || ''
    form.description = product.description || ''
    form.categoryId = product.categoryId
    form.price = Number(product.price)
    form.stock = product.stock
    form.coverImage = product.coverImage || ''
    form.sort = product.sort
  },
  { immediate: true }
)

const submit = async () => {
  if (!formRef.value) {
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid || form.categoryId === undefined || form.price === undefined) {
    return
  }

  const basePayload = {
    name: form.name.trim(),
    subtitle: form.subtitle.trim() || undefined,
    description: form.description.trim() || undefined,
    categoryId: form.categoryId,
    price: form.price,
    coverImage: form.coverImage.trim() || undefined,
    sort: form.sort
  }

  if (props.mode === 'create') {
    emit('create', { ...basePayload, stock: form.stock })
  } else {
    emit('update', basePayload)
  }
}
</script>

<style scoped>
.product-form-panel {
  padding: 24px;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.product-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 20px;
}

.product-form-grid > * {
  min-width: 0;
}

.form-field-wide {
  grid-column: 1 / -1;
}

.product-form-panel :deep(.el-select),
.product-form-panel :deep(.el-input-number) {
  width: 100%;
}

.cover-preview {
  width: min(100%, 360px);
  aspect-ratio: 4 / 3;
  margin: 0 0 20px;
  overflow: hidden;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 18px;
  border-top: 1px solid #e3e7ed;
}

.form-actions .el-button {
  margin-left: 0;
}

.form-actions :deep(.el-button > span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

@media (max-width: 640px) {
  .product-form-panel {
    padding: 18px;
  }

  .product-form-grid {
    grid-template-columns: 1fr;
  }

  .form-field-wide {
    grid-column: auto;
  }

  .form-actions .el-button {
    flex: 1;
  }
}
</style>
