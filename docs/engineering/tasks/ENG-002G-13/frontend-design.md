# ENG-002G-13 FRONTEND 方案 E

FE-PLAN-04～06 的限定范围采用公共管理端、System、Infra 与环卫业务入口，保留公共组件实际需要的行业源码。未启用行业后端。候选总范围 954，包含官方 927 条原样路径、5 条调整、11 条有限新增及 11 条有限修改。

五个调整为 tsconfig.json、src/utils/routerHelper.ts、src/router/modules/remaining.ts、src/views/Login/SocialLogin.vue、src/views/Login/components/MobileForm.vue。前三项控制行业页面导入和路由。后两项清空批准的登录演示默认值，认证、校验、验证码和 Token 语义沿用固定官方实现。
