<template>
  <AppLayout>
    <section class="address-heading">
      <div>
        <p class="section-label">个人资料</p>
        <h1>收货地址</h1>
        <p>共 {{ addresses.length }} 个地址</p>
      </div>
      <el-button type="primary" @click="openCreateDialog">
        <Plus :size="18" />
        新增地址
      </el-button>
    </section>

    <section v-loading="loading" class="address-content">
      <div v-if="addresses.length" class="address-grid">
        <article v-for="address in addresses" :key="address.id" class="address-card">
          <div class="address-card-heading">
            <div>
              <strong>{{ address.receiverName }}</strong>
              <span>{{ address.receiverPhone }}</span>
            </div>
            <el-tag v-if="address.isDefault" size="small" type="success">默认地址</el-tag>
          </div>

          <p>
            {{ address.province }}{{ address.city }}{{ address.district }}
            {{ address.detailAddress }}
          </p>

          <div class="address-actions">
            <el-button
              v-if="!address.isDefault"
              text
              type="primary"
              @click="makeDefault(address)"
            >
              设为默认
            </el-button>
            <span v-else />
            <div>
              <el-tooltip content="编辑地址" placement="top">
                <el-button circle aria-label="编辑地址" @click="openEditDialog(address)">
                  <Pencil :size="16" />
                </el-button>
              </el-tooltip>
              <el-tooltip content="删除地址" placement="top">
                <el-button
                  circle
                  plain
                  type="danger"
                  aria-label="删除地址"
                  @click="removeAddress(address)"
                >
                  <Trash2 :size="16" />
                </el-button>
              </el-tooltip>
            </div>
          </div>
        </article>
      </div>

      <el-empty v-else-if="!loading" description="还没有收货地址">
        <el-button type="primary" @click="openCreateDialog">新增地址</el-button>
      </el-empty>
    </section>

    <AddressFormDialog
      v-model="dialogVisible"
      :address="editingAddress"
      :submitting="submitting"
      @submit="saveAddress"
    />
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Pencil, Plus, Trash2 } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import AddressFormDialog from '@/components/AddressFormDialog.vue'
import {
  createAddress,
  deleteAddress,
  getAddresses,
  setDefaultAddress,
  updateAddress,
  type Address,
  type AddressRequest
} from '@/api/addresses'
import { getApiErrorMessage } from '@/utils/apiError'

const addresses = ref<Address[]>([])
const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const editingAddress = ref<Address | null>(null)

const loadAddresses = async () => {
  loading.value = true
  try {
    const response = await getAddresses()
    addresses.value = response.data.data
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '收货地址加载失败'))
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  editingAddress.value = null
  dialogVisible.value = true
}

const openEditDialog = (address: Address) => {
  editingAddress.value = address
  dialogVisible.value = true
}

const saveAddress = async (payload: AddressRequest) => {
  submitting.value = true
  try {
    if (editingAddress.value) {
      await updateAddress(editingAddress.value.id, payload)
      ElMessage.success('收货地址已更新')
    } else {
      await createAddress(payload)
      ElMessage.success('收货地址已新增')
    }
    dialogVisible.value = false
    await loadAddresses()
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '收货地址保存失败'))
  } finally {
    submitting.value = false
  }
}

const makeDefault = async (address: Address) => {
  try {
    await setDefaultAddress(address.id)
    ElMessage.success('默认地址已更新')
    await loadAddresses()
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '默认地址设置失败'))
  }
}

const removeAddress = async (address: Address) => {
  try {
    await ElMessageBox.confirm(
      `确定删除“${address.receiverName}”的收货地址吗？`,
      '删除地址',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteAddress(address.id)
    ElMessage.success('收货地址已删除')
    await loadAddresses()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(getApiErrorMessage(error, '收货地址删除失败'))
    }
  }
}

onMounted(() => {
  void loadAddresses()
})
</script>

<style scoped>
.address-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

.address-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.address-heading p:last-child {
  margin: 8px 0 0;
  color: #697386;
}

.address-heading :deep(.el-button > span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.address-content {
  min-height: 320px;
}

.address-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.address-card {
  min-width: 0;
  padding: 20px;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.address-card-heading,
.address-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.address-card-heading strong,
.address-card-heading span {
  display: inline-block;
}

.address-card-heading strong {
  margin-right: 12px;
  font-size: 17px;
}

.address-card-heading span {
  color: #697386;
}

.address-card > p {
  min-height: 52px;
  margin: 18px 0;
  color: #4d596b;
  line-height: 1.7;
}

.address-actions {
  padding-top: 14px;
  border-top: 1px solid #e5e8ed;
}

.address-actions > div {
  display: flex;
  gap: 8px;
}

.address-actions .el-button {
  margin-left: 0;
}

@media (max-width: 700px) {
  .address-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 520px) {
  .address-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .address-heading .el-button {
    width: 100%;
  }
}
</style>
