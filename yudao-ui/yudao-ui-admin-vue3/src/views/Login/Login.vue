<template>
  <div
    :class="prefixCls"
    class="relative h-[100%] overflow-hidden bg-white dark:bg-[var(--login-bg-color)]"
  >
    <div class="relative flex h-full flex-col px-30px lt-sm:px-16px">
      <div
        class="flex items-center justify-between gap-12px pt-8px"
        style="color: var(--el-text-color-primary)"
      >
        <div class="flex items-center">
          <img alt="" class="mr-10px h-48px w-48px" src="@/assets/imgs/logo.png" />
          <span class="text-20px font-bold">绿港车载溯源计量计费系统</span>
        </div>
        <div class="flex h-48px items-center justify-end space-x-10px">
          <ThemeSwitch />
          <LocaleDropdown />
        </div>
      </div>
      <div class="min-h-0 flex-1 overflow-auto">
        <div class="mx-auto flex min-h-full w-full max-w-500px items-center justify-center py-24px">
          <Transition appear enter-active-class="animate__animated animate__bounceInRight">
            <div class="w-full">
              <LoginForm class="m-auto h-auto p-20px lt-xl:(rounded-3xl light:bg-white)" />
              <MobileForm class="m-auto h-auto p-20px lt-xl:(rounded-3xl light:bg-white)" />
            </div>
          </Transition>
        </div>
      </div>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { useDesign } from '@/hooks/web/useDesign'
import { ThemeSwitch } from '@/layout/components/ThemeSwitch'
import { LocaleDropdown } from '@/layout/components/LocaleDropdown'

import { LoginForm, MobileForm } from './components'

defineOptions({ name: 'Login' })

const { getPrefixCls } = useDesign()
const prefixCls = getPrefixCls('login')
</script>

<style lang="scss" scoped>
$prefix-cls: #{$namespace}-login;

.#{$prefix-cls} {
  overflow: auto;
}
</style>

<style lang="scss">
.dark .login-form {
  .el-divider__text {
    background-color: var(--login-bg-color);
  }

  .el-card {
    background-color: var(--login-bg-color);
  }
}
</style>
