<template>
  <ContentWrap title="厨余垃圾专题地图及项目运营空间视图">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="空间位置为人工声明的独立版本档案；不自动取主档地址、RFID、称重或轨迹。地图仅按声明坐标系展示，GCJ02/BD09、未知 CRS 和无位置对象只在列表保留。"
    />
    <el-alert
      v-if="!projectQueryPermitted"
      class="mt-12px"
      type="warning"
      :closable="false"
      show-icon
      title="当前账号没有项目查询权限，无法选择项目；空间页面不会猜测或代填默认项目。"
    />
    <el-form inline class="project-form" @submit.prevent="refreshAll">
      <el-form-item label="项目" required>
        <el-select
          v-model="projectId"
          filterable
          clearable
          class="w-300px"
          :disabled="!projectQueryPermitted || !projects.length"
          placeholder="请选择有权限的项目"
          @change="onProjectSelected"
        >
          <el-option
            v-for="project in projects"
            :key="project.id"
            :label="project.label"
            :value="project.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button
          type="primary"
          native-type="submit"
          :disabled="!validProject"
          :loading="anyLoading"
          >刷新全部已选图层</el-button
        >
      </el-form-item>
    </el-form>
    <el-alert
      v-if="projectNotice"
      class="mt-8px"
      type="warning"
      :closable="false"
      :title="projectNotice"
      show-icon
    />
  </ContentWrap>

  <ContentWrap v-if="validProject" title="空间与运营地图">
    <SpatialLayers
      v-model="layers"
      v-model:mode="mode"
      v-model:mapPickMode="mapPickMode"
      v-model:filters="filters"
      :loading="anyLoading"
      :project-id="projectId"
      :map-pick-ready="mapPickReady"
      :pick-target-ready="Boolean(selectedLocation && canWriteLocation(selectedLocation))"
      :map-pick-reason="mapConfig.reason"
      @refresh="refreshAll"
    />
    <el-alert
      v-if="mode === 'CGCS2000' && !mapConfig.usable"
      class="mt-12px"
      type="info"
      :closable="false"
      show-icon
      :title="mapConfig.reason"
    />
    <SpatialMap
      class="mt-12px"
      :mode="mode"
      :title="`${mode === 'WGS84' ? 'WGS84 无底图视图' : 'CGCS2000 独立视图'} · 项目 ${projectId}`"
      :locations="allMapLocations"
      :route-lines="routeLines"
      :track-lines="trackLines"
      :track-points="trackPoints"
      :map-config="mapConfig"
      :picking="mapPickMode"
      :selected-key="selectedKey"
      @pick-status="onPickStatus"
      @map-pick="onMapPick"
      @select="selectByKey"
    />
    <div v-if="selectedLocation" class="selected-detail mt-12px">
      <el-descriptions title="当前选中空间档案" border :column="3">
        <el-descriptions-item label="对象"
          >{{ objectTypeLabels[selectedLocation.type] }} {{ selectedLocation.producerId
          }}<span v-if="selectedLocation.servicePointId">
            / {{ selectedLocation.servicePointId }}</span
          ></el-descriptions-item
        >
        <el-descriptions-item label="当前主档"
          >{{ selectedLocation.name }} ·
          {{ selectedLocation.address || '未填写地址' }}</el-descriptions-item
        >
        <el-descriptions-item label="状态"
          >{{ stateLabels[selectedLocation.state] }} · 版本 {{ selectedLocation.version }} ·
          {{ selectedLocation.effective ? '有效' : '未生效' }}</el-descriptions-item
        >
        <el-descriptions-item label="坐标系">{{
          selectedLocation.latest?.position
            ? crsLabels[selectedLocation.latest.position.coordinateSystem]
            : '无位置版本'
        }}</el-descriptions-item>
        <el-descriptions-item label="原值经纬度">{{
          selectedLocation.latest?.position
            ? `${selectedLocation.latest.position.longitude}, ${selectedLocation.latest.position.latitude}`
            : '—'
        }}</el-descriptions-item>
        <el-descriptions-item label="来源">{{
          selectedLocation.latest?.position
            ? `${sourceKindLabels[selectedLocation.latest.position.sourceKind]} · ${sourceProviderLabels[selectedLocation.latest.position.sourceProvider]}`
            : '—'
        }}</el-descriptions-item>
      </el-descriptions>
      <el-alert
        v-if="snapshotMismatch(selectedLocation)"
        class="mt-8px"
        type="warning"
        :closable="false"
        title="当前主档名称/地址已变化，位置快照未自动调整；请人工核对。"
        show-icon
      />
    </div>
    <div v-if="mapNotice" class="map-notice mt-8px">{{ mapNotice }}</div>
  </ContentWrap>

  <el-empty v-else description="请先选择有权限的项目；页面不会自动创建或默认选择项目。" />

  <ContentWrap v-if="validProject" title="空间档案管理与版本历史">
    <el-alert
      v-if="locationPermissionMessage"
      type="warning"
      :closable="false"
      :title="locationPermissionMessage"
      show-icon
    />
    <div class="location-toolbar">
      <el-radio-group v-model="locationType" @change="onLocationTypeChange">
        <el-radio-button value="PRODUCER" :disabled="!canReadProducer">责任主体</el-radio-button>
        <el-radio-button value="SERVICE_POINT" :disabled="!canReadPoint">服务点</el-radio-button>
      </el-radio-group>
      <el-input
        v-model="locationName"
        class="w-190px"
        clearable
        maxlength="64"
        placeholder="按名称字面匹配"
        @keyup.enter="applyLocationFilters"
      />
      <el-select v-model="locationArchiveStatus" class="w-130px" @change="applyLocationFilters">
        <el-option label="启用档案" value="0" />
        <el-option label="停用档案" value="1" />
        <el-option label="全部档案" value="ALL" />
      </el-select>
      <el-button type="primary" @click="applyLocationFilters">查询空间档案</el-button>
      <el-select v-model="locationPageSize" class="w-100px" @change="changeLocationPageSize">
        <el-option :value="20" label="20 条" />
        <el-option :value="50" label="50 条" />
        <el-option :value="100" label="100 条" />
      </el-select>
    </div>
    <el-table
      v-loading="layerLoading.locations"
      :data="locationTableRows"
      row-key="producerId"
      border
      class="mt-12px"
      @row-click="selectLocation"
    >
      <el-table-column label="对象编号" min-width="170">
        <template #default="{ row }"
          >{{ row.producerId
          }}<span v-if="row.servicePointId"> / {{ row.servicePointId }}</span></template
        >
      </el-table-column>
      <el-table-column prop="name" label="主档名称" min-width="170" show-overflow-tooltip />
      <el-table-column prop="address" label="主档地址" min-width="170" show-overflow-tooltip />
      <el-table-column label="档案/有效" width="120">
        <template #default="{ row }"
          ><el-tag :type="row.archiveStatus === 0 ? 'success' : 'info'">{{
            row.archiveStatus === 0 ? '启用' : '停用'
          }}</el-tag>
          · {{ row.effective ? '有效' : '不生效' }}</template
        >
      </el-table-column>
      <el-table-column label="位置状态" width="140">
        <template #default="{ row }"
          ><el-tag
            :type="
              row.state === 'REGISTERED'
                ? 'success'
                : row.state === 'WITHDRAWN'
                  ? 'info'
                  : 'warning'
            "
            >{{ stateLabels[row.state] }}</el-tag
          >
          · v{{ row.version }}</template
        >
      </el-table-column>
      <el-table-column label="坐标系/原值" min-width="210">
        <template #default="{ row }">
          <template v-if="row.latest?.position">
            <div>{{ crsLabels[row.latest.position.coordinateSystem] }}</div>
            <div class="cell-note"
              >{{ row.latest.position.longitude }}, {{ row.latest.position.latitude }}</div
            >
          </template>
          <span v-else class="cell-note">无位置</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="270" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click.stop="openHistory(row)">历史</el-button>
          <el-button
            v-if="canWriteLocation(row)"
            link
            type="primary"
            @click.stop="openLocationDialog(row)"
            >登记/编辑</el-button
          >
          <el-button
            v-if="canWriteLocation(row) && row.state === 'REGISTERED'"
            link
            type="danger"
            @click.stop="openWithdraw(row)"
            >撤销</el-button
          >
          <el-button
            v-if="canWriteLocation(row)"
            link
            type="primary"
            @click.stop="startMapPick(row)"
            >地图选点</el-button
          >
        </template>
      </el-table-column>
    </el-table>
    <el-empty
      v-if="!layerLoading.locations && !locationTableRows.length"
      description="当前页没有符合条件的空间档案"
      :image-size="70"
    />
    <div class="table-pagination">
      <el-pagination
        v-model:current-page="locationPageNo"
        :page-size="locationPageSize"
        :total="locationTableTotal"
        layout="total, prev, pager, next"
        @current-change="loadLocations"
      />
    </div>
  </ContentWrap>

  <ContentWrap v-if="validProject" title="项目运营空间图层">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="以下图层按需读取当前项目和当前页；不自动遍历后续页，不把空间档案反写到称重、任务、交付、账单或异常事实。"
    />
    <el-alert
      v-if="layerErrors.vehicles"
      class="mt-8px"
      type="warning"
      :closable="false"
      :title="layerErrors.vehicles"
      show-icon
    />
    <template v-if="layers.includes('vehicles')">
      <el-divider content-position="left">G20 当前厨余车辆</el-divider>
      <el-table v-loading="layerLoading.vehicles" :data="vehicleRows" border>
        <el-table-column prop="plate" label="车牌" width="140" />
        <el-table-column label="当前定位状态" width="130"
          ><template #default="{ row }"
            ><el-tag :type="row.positionState === 'FRESH' ? 'success' : 'warning'">{{
              row.positionState
            }}</el-tag></template
          ></el-table-column
        >
        <el-table-column label="原位置（WGS84）" min-width="230"
          ><template #default="{ row }"
            ><template v-if="row.position"
              ><div>{{ row.position.longitude }}, {{ row.position.latitude }}</div
              ><div class="cell-note"
                >{{ formatUtc(row.position.capturedAt) }} · 源 {{ row.position.sourceKind }}</div
              ></template
            ><span v-else class="cell-note">无有效定位</span></template
          ></el-table-column
        >
        <el-table-column label="诊断/过期" min-width="180"
          ><template #default="{ row }"
            ><span v-if="row.diagnostic"
              >{{ row.diagnostic.reason }} · {{ formatUtc(row.diagnostic.receivedAt) }}</span
            ><span v-else class="cell-note">正常</span></template
          ></el-table-column
        >
        <el-table-column label="操作" width="150"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="openTrack(row)"
              >历史轨迹（G20）</el-button
            ></template
          ></el-table-column
        >
      </el-table>
      <div class="table-pagination"
        ><el-pagination
          v-model:current-page="vehiclePageNo"
          :page-size="vehiclePageSize"
          :total="vehicleTotal"
          layout="total, prev, pager, next"
          @current-change="loadVehicles"
      /></div>
      <p class="source-note"
        >当前车辆按真实项目归属及当前 KITCHEN 类别筛选；历史轨迹保留原 G20
        轨迹语义，可能包含历史类别，不把轨迹接成道路导航。</p
      >
    </template>

    <el-alert
      v-if="layerErrors.routes"
      class="mt-12px"
      type="warning"
      :closable="false"
      :title="layerErrors.routes"
      show-icon
    />
    <template v-if="layers.includes('routes')">
      <el-divider content-position="left">G24 固定线路（仅 KITCHEN）</el-divider>
      <el-table v-loading="layerLoading.routes" :data="routeRows" border @row-click="openRoute">
        <el-table-column prop="name" label="线路名称" min-width="180" />
        <el-table-column prop="currentVersion" label="版本" width="80" />
        <el-table-column prop="pointCount" label="节点数" width="80" />
        <el-table-column label="操作" width="130"
          ><template #default="{ row }"
            ><el-button link type="primary" @click.stop="openRoute(row)"
              >查看节点</el-button
            ></template
          ></el-table-column
        >
      </el-table>
      <p class="source-note"
        >线路来源页第 {{ routeSourcePageNo }} 页，原始页共
        {{ routeSourceRawTotal ?? '未知' }} 条（该接口无类别参数；本表剔除非 KITCHEN
        行，不把本页当作全部线路）。</p
      >
      <template v-if="routeDetail">
        <el-descriptions border :column="3" class="mt-10px">
          <el-descriptions-item label="线路">{{ routeDetail.name }}</el-descriptions-item>
          <el-descriptions-item label="类别">{{ routeDetail.wasteType }}</el-descriptions-item>
          <el-descriptions-item label="版本节点"
            >{{ routeDetail.points.length }} 个</el-descriptions-item
          >
        </el-descriptions>
        <el-alert
          v-if="routeUnavailable"
          class="mt-8px"
          type="warning"
          :closable="false"
          :title="routeUnavailable"
          show-icon
        />
        <el-table :data="routeDetail.points" border class="mt-8px">
          <el-table-column prop="sequenceNo" label="顺序" width="70" />
          <el-table-column prop="producerId" label="主体编号" width="130" />
          <el-table-column prop="servicePointId" label="服务点编号" width="130" />
          <el-table-column prop="producerName" label="主体名称快照" min-width="160" />
          <el-table-column prop="pointName" label="服务点名称快照" min-width="160" />
          <el-table-column label="当前空间档案" min-width="150"
            ><template #default="{ row }">{{ routeLocationLabel(row) }}</template></el-table-column
          >
        </el-table>
        <p class="source-note"
          >固定线路节点只作为人工顺序示意；当前台账不能覆盖节点坐标，缺号或不可图示节点会断线，不绘制导航或过去实际路径。</p
        >
      </template>
    </template>

    <el-alert
      v-if="layerErrors.tasks"
      class="mt-12px"
      type="warning"
      :closable="false"
      :title="layerErrors.tasks"
      show-icon
    />
    <template v-if="layers.includes('tasks')">
      <el-divider content-position="left">G17 KITCHEN 任务</el-divider>
      <el-table v-loading="layerLoading.tasks" :data="taskRows" border @row-click="openTask">
        <el-table-column prop="number" label="任务编号" width="130" />
        <el-table-column prop="name" label="任务名称" min-width="180" />
        <el-table-column prop="workDate" label="作业日期" width="120" />
        <el-table-column prop="plate" label="车辆" width="130" />
        <el-table-column label="操作" width="120"
          ><template #default="{ row }"
            ><el-button link type="primary" @click.stop="openTask(row)">详情</el-button></template
          ></el-table-column
        >
      </el-table>
      <div class="table-pagination"
        ><el-pagination
          v-model:current-page="taskPageNo"
          :page-size="taskPageSize"
          :total="taskTotal"
          layout="total, prev, pager, next"
          @current-change="loadTasks"
      /></div>
    </template>

    <el-alert
      v-if="layerErrors.statistics"
      class="mt-12px"
      type="warning"
      :closable="false"
      :title="layerErrors.statistics"
      show-icon
    />
    <template v-if="layers.includes('statistics')">
      <el-divider content-position="left">G16 厨余计量统计（原权限与原口径）</el-divider>
      <el-descriptions v-if="statisticsOverview" border :column="4">
        <el-descriptions-item label="时间窗（UTC）"
          >{{ statisticsOverview.window.from }} 至
          {{ statisticsOverview.window.to }}</el-descriptions-item
        >
        <el-descriptions-item label="记录数">{{
          statisticsOverview.summary.recordCount
        }}</el-descriptions-item>
        <el-descriptions-item label="有效记录">{{
          statisticsOverview.summary.effectiveCount
        }}</el-descriptions-item>
        <el-descriptions-item label="有效重量（kg）">{{
          statisticsOverview.summary.effectiveKg ?? '未知'
        }}</el-descriptions-item>
        <el-descriptions-item label="主体重量（kg）">{{
          statisticsOverview.summary.assignedKg
        }}</el-descriptions-item>
        <el-descriptions-item label="口径"
          >{{ statisticsOverview.timeBasis }} · {{ statisticsOverview.zone }}</el-descriptions-item
        >
        <el-descriptions-item label="说明" :span="2"
          >主体/服务点总量按原接口返回；主体总量不重复分摊到子服务点。</el-descriptions-item
        >
      </el-descriptions>
      <el-table
        v-if="statisticsProducer?.list?.length"
        :data="statisticsProducer.list"
        border
        class="mt-8px"
      >
        <el-table-column prop="producerId" label="主体编号" width="130" />
        <el-table-column prop="producerName" label="主体名称" />
        <el-table-column prop="servicePointId" label="服务点编号" width="130" />
        <el-table-column prop="recordCount" label="记录数" width="90" />
        <el-table-column prop="effectiveKg" label="有效重量（kg）" width="150" />
      </el-table>
      <p v-if="statisticsProducer" class="source-note"
        >按服务点所见作用域查询；未匹配记录显示原接口的空结果，不补零、不猜测。</p
      >
    </template>

    <el-alert
      v-if="layerErrors.analysis"
      class="mt-12px"
      type="warning"
      :closable="false"
      :title="layerErrors.analysis"
      show-icon
    />
    <template v-if="layers.includes('analysis')">
      <el-divider content-position="left">G21 项目运营月度分析（全类别口径）</el-divider>
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="本层调用 G21 原 monthly 接口，只展示 WEIGHING/TASK/DELIVERY，不请求 BILLING；标签为项目全垃圾类别口径，不把全类数据称为厨余。"
      />
      <el-descriptions v-if="monthlyAnalysis" border :column="3" class="mt-8px">
        <el-descriptions-item label="项目">{{ monthlyAnalysis.projectId }}</el-descriptions-item>
        <el-descriptions-item label="月份">{{ monthlyAnalysis.month }}</el-descriptions-item>
        <el-descriptions-item label="查询时刻（上海）">{{
          formatUtc(monthlyAnalysis.queriedAt)
        }}</el-descriptions-item>
        <el-descriptions-item v-if="monthlyAnalysis.weighing" label="称重有效重量（kg）">{{
          monthlyAnalysis.weighing.overview.effectiveKg ?? '未知'
        }}</el-descriptions-item>
        <el-descriptions-item v-if="monthlyAnalysis.task" label="任务总数">{{
          monthlyAnalysis.task.overview.totalCount
        }}</el-descriptions-item>
        <el-descriptions-item v-if="monthlyAnalysis.delivery" label="交付批次总数">{{
          monthlyAnalysis.delivery.batches.totalCount
        }}</el-descriptions-item>
      </el-descriptions>
    </template>

    <el-alert
      v-if="layerErrors.facilities"
      class="mt-12px"
      type="warning"
      :closable="false"
      :title="layerErrors.facilities"
      show-icon
    />
    <template v-if="layers.includes('facilities')">
      <el-divider content-position="left">G18 项目末端设施</el-divider>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="设施坐标体系未确认，本层只在列表展示名称/地址/既有信息，不把未经证实的经纬度上图。"
      />
      <el-table v-loading="layerLoading.facilities" :data="facilityRows" border class="mt-8px">
        <el-table-column prop="facilityName" label="设施名称" min-width="180" />
        <el-table-column prop="address" label="地址" min-width="220" />
        <el-table-column prop="operatorName" label="运营方" min-width="150" />
        <el-table-column prop="contactName" label="联系人" width="110" />
        <el-table-column prop="status" label="状态" width="90"
          ><template #default="{ row }">{{
            row.status === 0 ? '启用' : '停用'
          }}</template></el-table-column
        >
      </el-table>
    </template>

    <el-alert
      v-if="layerErrors.exceptions"
      class="mt-12px"
      type="warning"
      :closable="false"
      :title="layerErrors.exceptions"
      show-icon
    />
    <template v-if="layers.includes('exceptions')">
      <el-divider content-position="left">G22 项目异常事件（来源权限原样）</el-divider>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="异常位置未确认：只在已授权项目列表中显示，不通过轨迹、设施、地址或名称推定坐标。"
      />
      <el-table v-loading="layerLoading.exceptions" :data="exceptionRows" border class="mt-8px">
        <el-table-column prop="sourceType" label="来源类型" width="120"
          ><template #default="{ row }">{{
            sourceTypeLabels[row.sourceType]
          }}</template></el-table-column
        >
        <el-table-column prop="title" label="事件标题" min-width="180" />
        <el-table-column prop="exceptionType" label="异常类型" min-width="170" />
        <el-table-column label="状态" width="130"
          ><template #default="{ row }">{{
            statusLabels[row.status] ?? row.status
          }}</template></el-table-column
        >
        <el-table-column label="位置" width="150"
          ><template #default>位置未确认，不上图</template></el-table-column
        >
        <el-table-column label="操作" width="100"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="openException(row)">详情</el-button></template
          ></el-table-column
        >
      </el-table>
    </template>
  </ContentWrap>

  <LocationDialog
    v-model="locationDialogVisible"
    :target="locationDialogTarget"
    :map-pick-ready="mapPickReady"
    :picked="pickedCoordinate"
    @saved="onLocationSaved"
  />
  <LocationHistory v-model="historyDialogVisible" :object-key="historyKey" />

  <el-dialog v-model="withdrawDialogVisible" title="撤销当前空间位置" width="520px">
    <template v-if="withdrawTarget">
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="撤销只追加新版本，删除当前有效标记但不删除旧版本，也不修改主档。"
      />
      <el-descriptions border :column="2" class="mt-12px">
        <el-descriptions-item label="对象"
          >{{ objectTypeLabels[withdrawTarget.type] }} {{ withdrawTarget.producerId
          }}<span v-if="withdrawTarget.servicePointId">
            / {{ withdrawTarget.servicePointId }}</span
          ></el-descriptions-item
        >
        <el-descriptions-item label="当前版本">{{ withdrawTarget.version }}</el-descriptions-item>
      </el-descriptions>
      <el-form label-width="88px" class="mt-12px" @submit.prevent="confirmWithdraw">
        <el-form-item label="撤销原因" required
          ><el-input
            v-model="withdrawReason"
            type="textarea"
            :rows="2"
            maxlength="256"
            show-word-limit
        /></el-form-item>
      </el-form>
    </template>
    <template #footer
      ><el-button @click="withdrawDialogVisible = false">取消</el-button
      ><el-button type="danger" :loading="withdrawSaving" @click="confirmWithdraw"
        >确认撤销</el-button
      ></template
    >
  </el-dialog>

  <el-dialog
    v-model="trackDialogVisible"
    title="历史车辆轨迹（原 G20 语义）"
    width="900px"
    @closed="clearTrack"
  >
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="轨迹可能包含历史车辆类别，不承诺全程厨余；时间断点、不同来源或缺失坐标会断线，不构成道路导航。"
    />
    <el-form inline class="mt-10px">
      <el-form-item label="开始（UTC）"
        ><el-input v-model.trim="trackFrom" class="w-230px" placeholder="2026-12-27T00:00:00Z"
      /></el-form-item>
      <el-form-item label="结束（UTC）"
        ><el-input v-model.trim="trackTo" class="w-230px" placeholder="2026-12-27T02:00:00Z"
      /></el-form-item>
      <el-form-item label="每页"
        ><el-select v-model="trackLimit" class="w-100px"
          ><el-option :value="100" label="100" /><el-option :value="200" label="200" /><el-option
            :value="500"
            label="500" /></el-select
      ></el-form-item>
      <el-button type="primary" :loading="trackLoading" @click="loadTrack(true)">查询</el-button>
    </el-form>
    <el-alert v-if="trackError" type="warning" :closable="false" :title="trackError" show-icon />
    <el-table v-loading="trackLoading" :data="trackRows" border max-height="440" class="mt-10px">
      <el-table-column prop="capturedAt" label="采集时间（UTC）" width="190" />
      <el-table-column prop="longitude" label="经度（WGS84 原值）" width="150" />
      <el-table-column prop="latitude" label="纬度（WGS84 原值）" width="150" />
      <el-table-column prop="sourceKind" label="来源" width="80" />
      <el-table-column prop="accuracyM" label="精度（米）" width="120" />
      <el-table-column prop="historyId" label="车辆历史归属" width="150" />
    </el-table>
    <div class="table-pagination"
      ><el-button v-if="trackCursor" :loading="trackLoading" @click="loadTrack(false)"
        >下一页（最多 {{ trackLimit }} 点）</el-button
      ></div
    >
  </el-dialog>

  <el-dialog v-model="taskDetailVisible" title="G17 收运任务详情" width="820px">
    <template v-if="taskDetail">
      <el-descriptions border :column="3">
        <el-descriptions-item label="任务">{{ taskDetail.task.number }}</el-descriptions-item>
        <el-descriptions-item label="名称">{{ taskDetail.task.name }}</el-descriptions-item>
        <el-descriptions-item label="项目">{{ taskDetail.task.projectId }}</el-descriptions-item>
        <el-descriptions-item label="车辆">{{ taskDetail.task.plate }}</el-descriptions-item>
        <el-descriptions-item label="垃圾类别">{{
          taskDetail.task.wasteType
        }}</el-descriptions-item>
        <el-descriptions-item label="作业日期">{{ taskDetail.task.workDate }}</el-descriptions-item>
      </el-descriptions>
      <el-button class="mt-10px" @click="resolveTaskPoints"
        >解析当前空间位置（按精确对象键）</el-button
      >
      <el-alert
        v-if="taskResolveMessage"
        class="mt-8px"
        type="warning"
        :closable="false"
        :title="taskResolveMessage"
        show-icon
      />
      <el-table :data="taskDetail.points.list" border class="mt-8px">
        <el-table-column prop="sequenceNo" label="顺序" width="70" />
        <el-table-column prop="producerId" label="主体编号" width="130" />
        <el-table-column prop="servicePointId" label="服务点编号" width="130" />
        <el-table-column prop="producerName" label="主体名称快照" />
        <el-table-column prop="result" label="结果" width="90" />
      </el-table>
      <p class="source-note"
        >任务点位不会自动关联车辆轨迹、账单或空间来源；只在你点击解析时按精确键读取当前位置。</p
      >
    </template>
  </el-dialog>

  <el-dialog v-model="exceptionDetailVisible" title="G22 异常事件详情" width="720px">
    <template v-if="exceptionDetail">
      <el-descriptions border :column="2">
        <el-descriptions-item label="事件">{{ exceptionDetail.id }}</el-descriptions-item>
        <el-descriptions-item label="来源"
          >{{ sourceTypeLabels[exceptionDetail.sourceType] }}
          {{ exceptionDetail.sourceId ?? '' }}</el-descriptions-item
        >
        <el-descriptions-item label="状态">{{
          statusLabels[exceptionDetail.status] ?? exceptionDetail.status
        }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{
          exceptionDetail.exceptionType
        }}</el-descriptions-item>
        <el-descriptions-item label="标题" :span="2">{{
          exceptionDetail.title
        }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{
          exceptionDetail.description
        }}</el-descriptions-item>
        <el-descriptions-item label="位置" :span="2"
          >未确认，不推定坐标、不上图</el-descriptions-item
        >
      </el-descriptions>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import {
  SpatialApi,
  type SpatialKey,
  type SpatialLocation,
  type SpatialPageQuery,
  type SpatialVersionResult
} from '@/api/sanitation/spatial'
import { ArchiveApi as ProjectApi, type ArchiveRow } from '@/api/sanitation/project'
import {
  CollectionStatisticsApi,
  type StatisticsQuery,
  type StatisticsResult
} from '@/api/sanitation/statistics'
import { AnalysisApi, type MonthlyAnalysis } from '@/api/sanitation/analysis'
import { CollectionApi, type Detail as TaskDetail, type Task } from '@/api/sanitation/collection'
import {
  CollectionTemplateApi,
  type RouteDetail,
  type RouteSummary
} from '@/api/sanitation/collection/templates'
import { FacilityApi, type Facility } from '@/api/sanitation/facility'
import {
  ExceptionCaseApi,
  sourceTypeLabels,
  statusLabels,
  type EventDetail,
  type EventRow,
  type SourceType
} from '@/api/sanitation/exceptioncase'
import { TrackApi, type TrackPoint } from '@/api/sanitation/track'
import { checkPermi } from '@/utils/permission'
import { useMessage } from '@/hooks/web/useMessage'
import SpatialLayers from './SpatialLayers.vue'
import SpatialMap from './SpatialMap.vue'
import LocationDialog from './LocationDialog.vue'
import LocationHistory from './LocationHistory.vue'
import { readSpatialMapConfig } from './mapConfig'
import {
  canDrawOnMap,
  crsLabels,
  formatUtc,
  isSafeId,
  keyOf,
  newSpatialRequestId,
  objectTypeLabels,
  snapshotMismatch,
  sourceKindLabels,
  sourceProviderLabels,
  stateLabels,
  stringId,
  type SpatialFilterState,
  type SpatialLayerKey
} from './spatialModel'

defineOptions({ name: 'SanitationSpatialMap' })

type Mode = 'WGS84' | 'CGCS2000'
type MapPick = { longitude: string; latitude: string; coordinateSystem: 'CGCS2000' }
type LocationType = 'PRODUCER' | 'SERVICE_POINT'

const message = useMessage()
const mapConfig = readSpatialMapConfig()
const projectId = ref('')
const projects = ref<{ id: string; label: string }[]>([])
const projectQueryPermitted = ref(checkPermi(['sanitation:project:query']))
const projectNotice = ref('')
const layers = ref<SpatialLayerKey[]>(['locations', 'vehicles'])
const mode = ref<Mode>('WGS84')
const mapPickMode = ref(false)
const mapPickReady = ref(false)
const pickedCoordinate = ref<MapPick | null>(null)
const locationDialogFromMapPick = ref(false)
const filters = ref<SpatialFilterState>({ from: '', to: '', month: '' })
const selectedKey = ref('')
const selectedLocation = ref<SpatialLocation | null>(null)
const layerLoading = reactive<Record<SpatialLayerKey, boolean>>({
  locations: false,
  vehicles: false,
  routes: false,
  tasks: false,
  statistics: false,
  analysis: false,
  facilities: false,
  exceptions: false
})
const layerErrors = reactive<Record<SpatialLayerKey, string>>({
  locations: '',
  vehicles: '',
  routes: '',
  tasks: '',
  statistics: '',
  analysis: '',
  facilities: '',
  exceptions: ''
})
let projectGeneration = 0
let disposed = false
let trackTicket = 0
const layerTicket: Record<SpatialLayerKey, number> = {
  locations: 0,
  vehicles: 0,
  routes: 0,
  tasks: 0,
  statistics: 0,
  analysis: 0,
  facilities: 0,
  exceptions: 0
}

const producerRows = ref<SpatialLocation[]>([])
const pointRows = ref<SpatialLocation[]>([])
const producerTotal = ref(0)
const pointTotal = ref(0)
const locationType = ref<LocationType>('PRODUCER')
const locationName = ref('')
const locationArchiveStatus = ref<'0' | '1' | 'ALL'>('0')
const locationPageNo = ref(1)
const locationPageSize = ref(20)
const locationPermissionMessage = ref('')

const vehicleRows = ref<import('@/api/sanitation/spatial').SpatialVehicle[]>([])
const vehicleTotal = ref(0)
const vehiclePageNo = ref(1)
const vehiclePageSize = ref(20)
const trackDialogVisible = ref(false)
const trackVehicle = ref<import('@/api/sanitation/spatial').SpatialVehicle | null>(null)
const trackFrom = ref('')
const trackTo = ref('')
const trackLimit = ref(200)
const trackRows = ref<TrackPoint[]>([])
const trackCursor = ref<string | null>(null)
const trackLoading = ref(false)
const trackError = ref('')

const routeRows = ref<RouteSummary[]>([])
const routeSourcePageNo = ref(1)
const routeSourceRawTotal = ref<number | null>(null)
const routeDetail = ref<RouteDetail | null>(null)
const routeResolved = ref<SpatialLocation[]>([])
const routeUnavailable = ref('')
let routeTicket = 0
let taskDetailTicket = 0
let exceptionDetailTicket = 0

const taskRows = ref<Task[]>([])
const taskTotal = ref(0)
const taskPageNo = ref(1)
const taskPageSize = ref(20)
const taskDetail = ref<TaskDetail | null>(null)
const taskDetailVisible = ref(false)
const taskResolved = ref<SpatialLocation[]>([])
const taskResolveMessage = ref('')

const statisticsOverview = ref<StatisticsResult | null>(null)
const statisticsProducer = ref<StatisticsResult | null>(null)
const monthlyAnalysis = ref<MonthlyAnalysis | null>(null)
const facilityRows = ref<Facility[]>([])
const exceptionRows = ref<EventRow[]>([])
const exceptionDetail = ref<EventDetail | null>(null)
const exceptionDetailVisible = ref(false)

const locationDialogVisible = ref(false)
const locationDialogTarget = ref<SpatialLocation | null>(null)
const historyDialogVisible = ref(false)
const historyKey = ref<SpatialKey | null>(null)
const withdrawDialogVisible = ref(false)
const withdrawTarget = ref<SpatialLocation | null>(null)
const withdrawReason = ref('')
const withdrawRequestId = ref('')
const withdrawSaving = ref(false)

const validProject = computed(() => isSafeId(projectId.value))
const anyLoading = computed(() => Object.values(layerLoading).some(Boolean))
const canReadProducer = computed(() =>
  allPermitted(['sanitation:spatial:query', 'sanitation:producer:query'])
)
const canReadPoint = computed(() =>
  allPermitted([
    'sanitation:spatial:query',
    'sanitation:producer:query',
    'sanitation:service-point:query'
  ])
)
const canWriteProducer = computed(() =>
  allPermitted([
    'sanitation:spatial:query',
    'sanitation:spatial:manage',
    'sanitation:producer:query',
    'sanitation:producer:update'
  ])
)
const canWritePoint = computed(() =>
  allPermitted([
    'sanitation:spatial:query',
    'sanitation:spatial:manage',
    'sanitation:producer:query',
    'sanitation:service-point:query',
    'sanitation:service-point:update'
  ])
)
const locationTableRows = computed(() =>
  locationType.value === 'PRODUCER' ? producerRows.value : pointRows.value
)
const locationTableTotal = computed(() =>
  locationType.value === 'PRODUCER' ? producerTotal.value : pointTotal.value
)
const allMapLocations = computed(() => {
  const map = new Map<string, SpatialLocation>()
  if (layers.value.includes('locations')) {
    for (const item of [...producerRows.value, ...pointRows.value]) map.set(keyOf(item), item)
  }
  if (layers.value.includes('routes'))
    for (const item of routeResolved.value) map.set(keyOf(item), item)
  if (layers.value.includes('tasks'))
    for (const item of taskResolved.value) map.set(keyOf(item), item)
  return [...map.values()]
})

const routeLines = computed(() => {
  const detail = routeDetail.value
  if (!detail || routeUnavailable.value) return []
  const locations = new Map(routeResolved.value.map((item) => [keyOf(item), item]))
  const result: Array<{ id: string; crs: Mode; coordinates: Array<[number, number]> }> = []
  let current: Array<[number, number]> = []
  const flush = () => {
    if (current.length >= 2)
      result.push({ id: `route-${result.length}`, crs: mode.value, coordinates: current })
    current = []
  }
  for (const point of detail.points) {
    const key = keyOf({
      type: point.servicePointId ? 'SERVICE_POINT' : 'PRODUCER',
      producerId: point.producerId,
      servicePointId: point.servicePointId ?? null
    } as SpatialLocation)
    const location = locations.get(key)
    if (!location || !canDrawOnMap(location, mode.value)) {
      flush()
      continue
    }
    const position = location.latest?.position
    if (!position) {
      flush()
      continue
    }
    current.push([Number(position.longitude), Number(position.latitude)])
  }
  flush()
  return result
})

const trackLines = computed(() => {
  const result: Array<{ id: string; crs: Mode; coordinates: Array<[number, number]> }> = []
  let current: Array<[number, number]> = []
  let previous: TrackPoint | undefined
  const flush = () => {
    if (current.length >= 2)
      result.push({ id: `track-${result.length}`, crs: 'WGS84', coordinates: current })
    current = []
  }
  for (const point of trackRows.value) {
    const coord: [number, number] = [Number(point.longitude), Number(point.latitude)]
    const valid =
      Number.isFinite(coord[0]) &&
      Number.isFinite(coord[1]) &&
      Math.abs(coord[0]) <= 180 &&
      Math.abs(coord[1]) <= 90
    const gap = previous ? Date.parse(point.capturedAt) - Date.parse(previous.capturedAt) : 0
    if (
      !valid ||
      (previous &&
        (previous.historyId !== point.historyId || !Number.isFinite(gap) || gap > 180000))
    )
      flush()
    if (valid) current.push(coord)
    previous = valid ? point : undefined
  }
  flush()
  return result
})
const trackPoints = computed(() =>
  trackRows.value.map((point) => ({
    id: point.eventId,
    coordinateSystem: 'WGS84' as const,
    longitude: point.longitude,
    latitude: point.latitude
  }))
)
const mapNotice = computed(() =>
  mode.value === 'WGS84'
    ? 'WGS84 视图不加载商业底图；仅显示同坐标系档案和原 G20 轨迹。'
    : mapPickReady.value
      ? '合成 CGCS2000 WMTS 能力与当前视图有效瓦片均已校验，可选点。'
      : mapConfig.configured
        ? '底图已配置，但能力或当前有效瓦片尚未就绪，MAP_PICK 已禁用。'
        : mapConfig.reason
)

function dateParts(date: Date) {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Shanghai',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).formatToParts(date)
  const value = (type: string) => parts.find((part) => part.type === type)?.value ?? '00'
  return { year: value('year'), month: value('month'), day: value('day') }
}
function shanghaiDate(offsetDays: number) {
  const { year, month, day } = dateParts(new Date(Date.now() + offsetDays * 86400000))
  return `${year}-${month}-${day}`
}
function currentMonth() {
  const { year, month } = dateParts(new Date())
  return `${year}-${month}`
}
function utcBoundary(date: string) {
  const parsed = Date.parse(`${date}T00:00:00+08:00`)
  return Number.isFinite(parsed) ? new Date(parsed).toISOString() : ''
}
function utcInput(hours: number) {
  return new Date(Date.now() + hours * 3600000).toISOString()
}
function allPermitted(permissions: string[]) {
  return permissions.every((permission) => checkPermi([permission]))
}
function canWriteLocation(row: SpatialLocation) {
  return row.type === 'PRODUCER' ? canWriteProducer.value : canWritePoint.value
}
function clearLayer(key: SpatialLayerKey) {
  if (key === 'locations') {
    producerRows.value = []
    pointRows.value = []
    producerTotal.value = 0
    pointTotal.value = 0
  }
  if (key === 'vehicles') {
    vehicleRows.value = []
    vehicleTotal.value = 0
    trackDialogVisible.value = false
    trackRows.value = []
  }
  if (key === 'routes') {
    routeRows.value = []
    routeDetail.value = null
    routeResolved.value = []
    routeUnavailable.value = ''
  }
  if (key === 'tasks') {
    taskRows.value = []
    taskTotal.value = 0
    taskDetail.value = null
    taskResolved.value = []
  }
  if (key === 'statistics') {
    statisticsOverview.value = null
    statisticsProducer.value = null
  }
  if (key === 'analysis') monthlyAnalysis.value = null
  if (key === 'facilities') facilityRows.value = []
  if (key === 'exceptions') {
    exceptionRows.value = []
    exceptionDetail.value = null
    exceptionDetailVisible.value = false
  }
  layerErrors[key] = ''
}
function clearMapInteraction() {
  routeTicket += 1
  taskDetailTicket += 1
  exceptionDetailTicket += 1
  mapPickMode.value = false
  pickedCoordinate.value = null
  if (locationDialogFromMapPick.value) {
    locationDialogVisible.value = false
    locationDialogTarget.value = null
    locationDialogFromMapPick.value = false
  }
  selectedKey.value = ''
  selectedLocation.value = null
  routeResolved.value = []
  taskResolved.value = []
  trackRows.value = []
}
function resetProjectData() {
  projectGeneration += 1
  for (const key of Object.keys(layerTicket) as SpatialLayerKey[]) {
    layerTicket[key] += 1
    layerLoading[key] = false
    clearLayer(key)
  }
  clearMapInteraction()
  locationDialogVisible.value = false
  historyDialogVisible.value = false
  withdrawDialogVisible.value = false
  trackDialogVisible.value = false
  taskDetailVisible.value = false
}
function onProjectSelected() {
  resetProjectData()
  locationPageNo.value = 1
  locationName.value = ''
  locationArchiveStatus.value = '0'
  locationType.value = 'PRODUCER'
  vehiclePageNo.value = 1
  taskPageNo.value = 1
  if (validProject.value) loadProjectLayers()
}

async function loadProjects() {
  if (disposed || !projectQueryPermitted.value) return
  try {
    const result = await ProjectApi.page({ pageNo: 1, pageSize: 100 })
    if (disposed) return
    if (Number(result.total) > result.list.length) {
      projectNotice.value =
        '可访问项目超过 100 条，无法完整列出；请按组织项目入口使用，页面不会猜测默认项目。'
    }
    projects.value = result.list.flatMap((row: ArchiveRow) => {
      const id = stringId(row.id)
      return id ? [{ id, label: `${String(row.projectName ?? id)}（${id}）` }] : []
    })
  } catch (error) {
    if (disposed) return
    projectNotice.value = '项目列表读取失败或无权访问，请核实项目授权后再操作。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('项目列表读取失败')
  }
}

async function loadLocations() {
  if (!validProject.value) return
  const project = projectId.value
  const ticket = ++layerTicket.locations
  layerLoading.locations = true
  layerErrors.locations = ''
  locationPermissionMessage.value = ''
  producerRows.value = []
  pointRows.value = []
  producerTotal.value = 0
  pointTotal.value = 0
  try {
    const archiveStatus =
      locationArchiveStatus.value === 'ALL' ? 'ALL' : Number(locationArchiveStatus.value)
    const common: Omit<SpatialPageQuery, 'type'> = {
      projectId: project,
      pageNo: locationPageNo.value,
      pageSize: locationPageSize.value,
      archiveStatus,
      name: locationName.value.trim() || undefined
    }
    if (canReadProducer.value) {
      const page = await SpatialApi.page({ ...common, type: 'PRODUCER' })
      if (ticket !== layerTicket.locations || project !== projectId.value) return
      producerRows.value = page.list
      producerTotal.value = page.total
    } else
      locationPermissionMessage.value = '当前账号缺少责任主体空间档案查询权限，未请求责任主体数据。'
    if (ticket !== layerTicket.locations || project !== projectId.value) return
    if (canReadPoint.value) {
      const page = await SpatialApi.page({ ...common, type: 'SERVICE_POINT' })
      if (ticket !== layerTicket.locations || project !== projectId.value) return
      pointRows.value = page.list
      pointTotal.value = page.total
    } else if (locationType.value === 'SERVICE_POINT') {
      locationPermissionMessage.value =
        '当前账号缺少服务点空间档案查询权限，服务点列表与地图均不加载。'
    }
  } catch (error) {
    if (ticket === layerTicket.locations)
      layerErrors.locations = '空间档案查询失败或当前权限不足，未展示旧数据。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('空间档案查询失败')
  } finally {
    if (ticket === layerTicket.locations) layerLoading.locations = false
  }
}

function applyLocationFilters() {
  locationPageNo.value = 1
  loadLocations()
}
function onLocationTypeChange() {
  locationPageNo.value = 1
  loadLocations()
}
function changeLocationPageSize() {
  locationPageNo.value = 1
  loadLocations()
}

async function loadVehicles() {
  if (
    !validProject.value ||
    !allPermitted(['sanitation:spatial:query', 'sanitation:track:query'])
  ) {
    vehicleRows.value = []
    vehicleTotal.value = 0
    layerErrors.vehicles = '缺少空间查询或 G20 轨迹查询权限，未加载车辆数据。'
    return
  }
  const project = projectId.value
  const ticket = ++layerTicket.vehicles
  layerLoading.vehicles = true
  layerErrors.vehicles = ''
  vehicleRows.value = []
  try {
    const result = await SpatialApi.vehicles({
      projectId: project,
      pageNo: vehiclePageNo.value,
      pageSize: vehiclePageSize.value
    })
    if (ticket !== layerTicket.vehicles || project !== projectId.value) return
    vehicleRows.value = result.list
    vehicleTotal.value = result.total
  } catch (error) {
    if (ticket === layerTicket.vehicles)
      layerErrors.vehicles = '车辆查询失败或当前权限不足，未展示旧数据。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('车辆查询失败')
  } finally {
    if (ticket === layerTicket.vehicles) layerLoading.vehicles = false
  }
}

function openTrack(row: import('@/api/sanitation/spatial').SpatialVehicle) {
  trackVehicle.value = row
  trackRows.value = []
  trackCursor.value = null
  trackError.value = ''
  trackFrom.value = utcInput(-12)
  trackTo.value = utcInput(1)
  trackDialogVisible.value = true
}
async function loadTrack(reset = true) {
  if (disposed || !trackVehicle.value || !validProject.value) return
  const ticket = ++trackTicket
  if (reset) {
    trackRows.value = []
    trackCursor.value = null
  }
  trackLoading.value = true
  trackError.value = ''
  try {
    const result = await TrackApi.history({
      projectId: projectId.value,
      vehicleId: trackVehicle.value.vehicleId,
      from: trackFrom.value,
      to: trackTo.value,
      cursor: reset ? undefined : (trackCursor.value ?? undefined),
      limit: trackLimit.value
    })
    if (ticket !== trackTicket || disposed) return
    trackRows.value = reset ? result.list : [...trackRows.value, ...result.list]
    trackCursor.value = result.nextCursor ?? null
  } catch (error) {
    if (ticket !== trackTicket || disposed) return
    trackError.value = '轨迹查询失败；请检查 UTC 时间窗口、分页上限及原 G20 权限。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('轨迹查询失败')
  } finally {
    if (ticket === trackTicket) trackLoading.value = false
  }
}
function clearTrack() {
  trackTicket += 1
  trackRows.value = []
  trackCursor.value = null
  trackVehicle.value = null
}

async function loadRoutes() {
  if (
    !validProject.value ||
    !allPermitted(['sanitation:spatial:query', 'sanitation:collection:route-query'])
  ) {
    routeRows.value = []
    routeDetail.value = null
    routeResolved.value = []
    layerErrors.routes = '缺少空间查询或 G24 线路查询权限，未加载线路数据。'
    return
  }
  const project = projectId.value
  const ticket = ++layerTicket.routes
  layerLoading.routes = true
  layerErrors.routes = ''
  routeRows.value = []
  routeDetail.value = null
  routeResolved.value = []
  try {
    const result = await CollectionTemplateApi.routePage({
      projectId: project,
      pageNo: 1,
      pageSize: 20,
      enabled: 1
    })
    if (ticket !== layerTicket.routes || project !== projectId.value) return
    routeSourcePageNo.value = 1
    routeSourceRawTotal.value = result.total
    routeRows.value = result.list.filter((row) => row.wasteType === 'KITCHEN')
  } catch (error) {
    if (ticket === layerTicket.routes)
      layerErrors.routes = '线路来源页查询失败或权限不足，未展示旧数据。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('线路查询失败')
  } finally {
    if (ticket === layerTicket.routes) layerLoading.routes = false
  }
}

async function openRoute(row: RouteSummary) {
  if (!validProject.value) return
  const project = projectId.value
  const ticket = ++routeTicket
  routeDetail.value = null
  routeResolved.value = []
  routeUnavailable.value = ''
  try {
    const detail = await CollectionTemplateApi.routeGet({ projectId: project, id: row.id })
    if (
      ticket !== routeTicket ||
      projectId.value !== project ||
      detail.projectId !== project ||
      detail.wasteType !== 'KITCHEN'
    ) {
      if (ticket === routeTicket)
        routeUnavailable.value = '当前线路不属于当前项目或类别，已拒绝展示。'
      return
    }
    routeDetail.value = detail
    if (detail.points.length > 100) {
      routeUnavailable.value = '线路节点超过 100 个，当前受限空间解析不执行。'
      return
    }
    const objects = detail.points.map((point) => ({
      type: point.servicePointId ? ('SERVICE_POINT' as const) : ('PRODUCER' as const),
      producerId: point.producerId,
      servicePointId: point.servicePointId ?? null
    }))
    try {
      const resolved = await SpatialApi.resolve({ projectId: project, objects })
      if (ticket === routeTicket && projectId.value === project) routeResolved.value = resolved
    } catch (error) {
      if (ticket === routeTicket)
        routeUnavailable.value = '当前空间位置不可用；仍保留已授权线路名称与顺序。'
      if (!(error as { isAxiosError?: boolean })?.isAxiosError)
        message.error('线路节点空间解析失败')
    }
  } catch (error) {
    if (ticket === routeTicket) routeUnavailable.value = '当前空间位置不可用；线路来源详情未取得。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('线路详情查询失败')
  }
}
function routeLocationLabel(point: { producerId: string; servicePointId?: string | null }) {
  const key = keyOf({
    type: point.servicePointId ? 'SERVICE_POINT' : 'PRODUCER',
    producerId: point.producerId,
    servicePointId: point.servicePointId ?? null
  } as SpatialLocation)
  const location = routeResolved.value.find((item) => keyOf(item) === key)
  if (!location) return '当前空间位置不可用'
  if (location.state === 'UNREGISTERED') return '未登记'
  if (location.state === 'WITHDRAWN') return '已撤销'
  return canDrawOnMap(location, mode.value) ? '可图示' : '同坐标系不可用'
}

async function loadTasks() {
  if (
    !validProject.value ||
    !allPermitted(['sanitation:spatial:query', 'sanitation:collection:query'])
  ) {
    taskRows.value = []
    taskTotal.value = 0
    layerErrors.tasks = '缺少空间查询或 G17 收运任务查询权限，未加载任务。'
    return
  }
  const project = projectId.value
  const ticket = ++layerTicket.tasks
  layerLoading.tasks = true
  layerErrors.tasks = ''
  taskRows.value = []
  taskTotal.value = 0
  try {
    const result = await CollectionApi.tasks({
      projectId: project,
      wasteType: 'KITCHEN',
      workDateFrom: filters.value.from,
      workDateTo: filters.value.to,
      pageNo: taskPageNo.value,
      pageSize: taskPageSize.value
    })
    if (ticket !== layerTicket.tasks || project !== projectId.value) return
    taskRows.value = result.list
    taskTotal.value = result.total
  } catch (error) {
    if (ticket === layerTicket.tasks) layerErrors.tasks = '任务查询失败或权限不足，未展示旧数据。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('任务查询失败')
  } finally {
    if (ticket === layerTicket.tasks) layerLoading.tasks = false
  }
}
async function openTask(row: Task) {
  const project = projectId.value
  const ticket = ++taskDetailTicket
  try {
    const detail = await CollectionApi.task(row.id, { pageNo: 1, pageSize: 20 })
    if (ticket !== taskDetailTicket || projectId.value !== project) return
    if (detail.task.projectId !== project) {
      message.warning('任务项目归属与当前项目不一致')
      return
    }
    taskDetail.value = detail
    taskResolved.value = []
    taskResolveMessage.value = ''
    taskDetailVisible.value = true
  } catch (error) {
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('任务详情查询失败')
  }
}
async function resolveTaskPoints() {
  if (!taskDetail.value) return
  const project = projectId.value
  const ticket = taskDetailTicket
  const points = taskDetail.value.points.list
  if (points.length > 100) {
    taskResolveMessage.value = '任务对象超过 100 个，当前受限解析不执行。'
    return
  }
  try {
    const resolved = await SpatialApi.resolve({
      projectId: project,
      objects: points.map((point) => ({
        type: point.servicePointId ? ('SERVICE_POINT' as const) : ('PRODUCER' as const),
        producerId: point.producerId,
        servicePointId: point.servicePointId ?? null
      }))
    })
    if (ticket !== taskDetailTicket || projectId.value !== project) return
    taskResolved.value = resolved
    taskResolveMessage.value =
      '已按任务对象的精确键读取当前空间档案；未登记或不可图示对象不会产生坐标。'
  } catch (error) {
    taskResolved.value = []
    taskResolveMessage.value = '任务对象当前空间位置不可用或权限不足，未展示部分结果。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('任务对象空间解析失败')
  }
}

async function loadStatistics() {
  if (
    !validProject.value ||
    !allPermitted([
      'sanitation:spatial:query',
      'sanitation:weighing:query',
      'sanitation:weighing-review:query',
      'sanitation:statistics:query'
    ])
  ) {
    statisticsOverview.value = null
    statisticsProducer.value = null
    layerErrors.statistics = '缺少 G16 秤重/审核/统计或空间查询权限，未加载统计。'
    return
  }
  const project = projectId.value
  const ticket = ++layerTicket.statistics
  layerLoading.statistics = true
  layerErrors.statistics = ''
  statisticsOverview.value = null
  statisticsProducer.value = null
  const from = utcBoundary(filters.value.from),
    to = utcBoundary(filters.value.to)
  if (!from || !to || Date.parse(to) <= Date.parse(from)) {
    layerLoading.statistics = false
    layerErrors.statistics = '业务日期范围无效。'
    return
  }
  try {
    const query: StatisticsQuery = {
      projectId: project,
      from,
      to,
      wasteType: 'KITCHEN',
      granularity: 'DAY',
      pageNo: 1,
      pageSize: 20
    }
    const overview = await CollectionStatisticsApi.overview(query)
    if (ticket !== layerTicket.statistics || project !== projectId.value) return
    const producer = await CollectionStatisticsApi.summary('producer', {
      ...query,
      byServicePoint: true
    })
    if (ticket !== layerTicket.statistics || project !== projectId.value) return
    statisticsOverview.value = overview
    statisticsProducer.value = producer
  } catch (error) {
    if (ticket === layerTicket.statistics)
      layerErrors.statistics = '统计查询失败或来源权限不足，未展示旧数据。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('统计查询失败')
  } finally {
    if (ticket === layerTicket.statistics) layerLoading.statistics = false
  }
}

const analysisSections = computed(() => {
  const allowed: Array<'WEIGHING' | 'TASK' | 'DELIVERY'> = []
  if (allPermitted(['sanitation:weighing:query'])) allowed.push('WEIGHING')
  if (allPermitted(['sanitation:collection:query'])) allowed.push('TASK')
  if (
    allPermitted([
      'sanitation:delivery:query',
      'sanitation:weighing:query',
      'sanitation:weighing-review:query'
    ])
  )
    allowed.push('DELIVERY')
  return allowed
})
async function loadAnalysis() {
  if (
    !validProject.value ||
    !allPermitted(['sanitation:analysis:query']) ||
    !analysisSections.value.length
  ) {
    monthlyAnalysis.value = null
    layerErrors.analysis = '缺少 G21 分析查询或任一来源板块权限，未请求月度分析。'
    return
  }
  const project = projectId.value
  const ticket = ++layerTicket.analysis
  layerLoading.analysis = true
  layerErrors.analysis = ''
  monthlyAnalysis.value = null
  try {
    const result = await AnalysisApi.monthly({
      projectId: project,
      month: filters.value.month,
      sections: analysisSections.value
    })
    if (ticket === layerTicket.analysis && project === projectId.value)
      monthlyAnalysis.value = result
  } catch (error) {
    if (ticket === layerTicket.analysis)
      layerErrors.analysis = '月度分析查询失败或来源权限不足，未展示旧数据。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('月度分析查询失败')
  } finally {
    if (ticket === layerTicket.analysis) layerLoading.analysis = false
  }
}

async function loadFacilities() {
  if (
    !validProject.value ||
    !allPermitted(['sanitation:spatial:query', 'sanitation:facility:query'])
  ) {
    facilityRows.value = []
    layerErrors.facilities = '缺少空间查询或 G18 设施查询权限，未加载设施。'
    return
  }
  const project = projectId.value
  const ticket = ++layerTicket.facilities
  layerLoading.facilities = true
  layerErrors.facilities = ''
  facilityRows.value = []
  try {
    const result = await FacilityApi.page({ projectId: project, pageNo: 1, pageSize: 20 })
    if (ticket === layerTicket.facilities && project === projectId.value)
      facilityRows.value = result.list
  } catch (error) {
    if (ticket === layerTicket.facilities)
      layerErrors.facilities = '设施查询失败或权限不足，未展示旧数据。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('设施查询失败')
  } finally {
    if (ticket === layerTicket.facilities) layerLoading.facilities = false
  }
}

const allowedExceptionSources = computed<SourceType[]>(() => {
  const result: SourceType[] = []
  if (!allPermitted(['sanitation:exception:query'])) return result
  result.push('MANUAL')
  if (allPermitted(['sanitation:collection:query'])) result.push('TASK', 'TASK_POINT')
  if (allPermitted(['sanitation:weighing:query', 'sanitation:weighing-review:query']))
    result.push('WEIGHING')
  if (
    allPermitted([
      'sanitation:delivery:query',
      'sanitation:weighing:query',
      'sanitation:weighing-review:query'
    ])
  )
    result.push('DELIVERY')
  return result
})
async function loadExceptions() {
  if (!validProject.value || !allPermitted(['sanitation:exception:query'])) {
    exceptionRows.value = []
    layerErrors.exceptions = '缺少异常查询权限，未加载事件。'
    return
  }
  const project = projectId.value
  const ticket = ++layerTicket.exceptions
  layerLoading.exceptions = true
  layerErrors.exceptions = ''
  exceptionRows.value = []
  try {
    const rows: EventRow[] = []
    for (const sourceType of allowedExceptionSources.value) {
      const page = await ExceptionCaseApi.page({
        projectId: project,
        sourceType,
        from: filters.value.from,
        to: filters.value.to,
        pageNo: 1,
        pageSize: 20
      })
      if (ticket !== layerTicket.exceptions || project !== projectId.value) return
      rows.push(...page.list)
    }
    exceptionRows.value = rows
  } catch (error) {
    if (ticket === layerTicket.exceptions)
      layerErrors.exceptions = '异常列表部分来源权限不足或查询失败，未展示部分旧数据。'
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('异常事件查询失败')
  } finally {
    if (ticket === layerTicket.exceptions) layerLoading.exceptions = false
  }
}
async function openException(row: EventRow) {
  const project = projectId.value
  const ticket = ++exceptionDetailTicket
  try {
    const detail = await ExceptionCaseApi.get({ projectId: project, id: row.id })
    if (ticket !== exceptionDetailTicket || projectId.value !== project) return
    if (detail.projectId !== project) {
      message.warning('异常事件项目归属不一致')
      return
    }
    exceptionDetail.value = detail
    exceptionDetailVisible.value = true
  } catch (error) {
    if (!(error as { isAxiosError?: boolean })?.isAxiosError) message.error('异常详情查询失败')
  }
}

async function loadLayer(key: SpatialLayerKey) {
  if (disposed || !validProject.value || layerLoading[key]) return
  if (key === 'locations') return loadLocations()
  if (key === 'vehicles') return loadVehicles()
  if (key === 'routes') return loadRoutes()
  if (key === 'tasks') return loadTasks()
  if (key === 'statistics') return loadStatistics()
  if (key === 'analysis') return loadAnalysis()
  if (key === 'facilities') return loadFacilities()
  if (key === 'exceptions') return loadExceptions()
}
async function loadProjectLayers() {
  for (const key of layers.value) {
    if (disposed) return
    await loadLayer(key)
  }
}
function refreshAll() {
  if (!validProject.value) return
  for (const key of layers.value) {
    layerTicket[key] += 1
    layerLoading[key] = false
    clearLayer(key)
  }
  loadProjectLayers()
}

watch(
  layers,
  async (next, previous) => {
    const now = new Set(next)
    for (const key of previous ?? [])
      if (!now.has(key)) {
        layerTicket[key] += 1
        clearLayer(key)
        layerLoading[key] = false
      }
    if (!validProject.value) return
    for (const key of next) if (!(previous ?? []).includes(key)) await loadLayer(key)
  },
  { deep: true }
)
watch([() => filters.value.from, () => filters.value.to, () => filters.value.month], async () => {
  if (!validProject.value) return
  for (const key of ['tasks', 'statistics', 'analysis', 'exceptions'] as SpatialLayerKey[]) {
    if (layers.value.includes(key)) await loadLayer(key)
  }
})
watch(mode, () => clearMapInteraction())

function onPickStatus(ready: boolean) {
  mapPickReady.value = ready
  if (!ready) {
    mapPickMode.value = false
    pickedCoordinate.value = null
    if (locationDialogFromMapPick.value) {
      locationDialogVisible.value = false
      locationDialogTarget.value = null
      locationDialogFromMapPick.value = false
    }
  }
}
function selectLocation(row: SpatialLocation) {
  selectedLocation.value = row
  selectedKey.value = keyOf(row)
}
function selectByKey(key: string) {
  const row = allMapLocations.value.find((item) => keyOf(item) === key)
  if (row) selectLocation(row)
}
function openHistory(row: SpatialLocation) {
  historyKey.value = {
    projectId: row.projectId,
    type: row.type,
    producerId: row.producerId,
    servicePointId: row.servicePointId
  }
  historyDialogVisible.value = true
}
function openLocationDialog(row: SpatialLocation) {
  locationDialogTarget.value = row
  pickedCoordinate.value = null
  locationDialogFromMapPick.value = false
  locationDialogVisible.value = true
}
function startMapPick(row: SpatialLocation) {
  selectLocation(row)
  if (mode.value !== 'CGCS2000') mode.value = 'CGCS2000'
  if (!mapPickReady.value) {
    message.warning('底图或目标瓦片尚未有效加载；MAP_PICK 已禁用，仍可人工登记已知坐标。')
    return
  }
  mapPickMode.value = true
  pickedCoordinate.value = null
}
function onMapPick(value: MapPick) {
  if (
    disposed ||
    !selectedLocation.value ||
    !mapPickReady.value ||
    !mapPickMode.value ||
    mode.value !== 'CGCS2000'
  )
    return
  pickedCoordinate.value = value
  mapPickMode.value = false
  locationDialogTarget.value = selectedLocation.value
  locationDialogFromMapPick.value = true
  locationDialogVisible.value = true
}
async function onLocationSaved(_result: SpatialVersionResult) {
  if (disposed) return
  pickedCoordinate.value = null
  mapPickMode.value = false
  locationDialogFromMapPick.value = false
  routeResolved.value = []
  taskResolved.value = []
  if (historyDialogVisible.value) historyDialogVisible.value = false
  if (validProject.value) await loadLocations()
}
function openWithdraw(row: SpatialLocation) {
  withdrawTarget.value = row
  withdrawReason.value = ''
  withdrawRequestId.value = newSpatialRequestId()
  withdrawDialogVisible.value = true
}
async function confirmWithdraw() {
  if (disposed || !withdrawTarget.value || !withdrawReason.value.trim()) {
    message.warning('请填写撤销原因')
    return
  }
  withdrawSaving.value = true
  try {
    const target = withdrawTarget.value
    await SpatialApi.withdraw({
      projectId: target.projectId,
      type: target.type,
      producerId: target.producerId,
      servicePointId: target.servicePointId,
      expectedVersion: target.version,
      requestId: withdrawRequestId.value,
      reason: withdrawReason.value.trim()
    })
    if (disposed) return
    message.success('位置撤销版本已保存')
    withdrawDialogVisible.value = false
    if (selectedLocation.value && keyOf(selectedLocation.value) === keyOf(target))
      selectedLocation.value = null
    routeResolved.value = []
    taskResolved.value = []
    await loadLocations()
  } catch {
    // Shared error handling keeps the dialog open for a safe retry with the same request ID.
  } finally {
    withdrawSaving.value = false
  }
}

onMounted(async () => {
  filters.value = { from: shanghaiDate(-29), to: shanghaiDate(1), month: currentMonth() }
  await loadProjects()
})
onBeforeUnmount(() => {
  disposed = true
  projectGeneration += 1
  for (const key of Object.keys(layerTicket) as SpatialLayerKey[]) layerTicket[key] += 1
  routeTicket += 1
  taskDetailTicket += 1
  exceptionDetailTicket += 1
  trackTicket += 1
  mapPickMode.value = false
  mapPickReady.value = false
  pickedCoordinate.value = null
  selectedKey.value = ''
  selectedLocation.value = null
  trackRows.value = []
  trackCursor.value = null
  producerRows.value = []
  pointRows.value = []
  vehicleRows.value = []
  routeRows.value = []
  routeDetail.value = null
  routeResolved.value = []
  taskRows.value = []
  taskDetail.value = null
  taskResolved.value = []
  statisticsOverview.value = null
  statisticsProducer.value = null
  monthlyAnalysis.value = null
  facilityRows.value = []
  exceptionRows.value = []
  exceptionDetail.value = null
  locationDialogVisible.value = false
  locationDialogFromMapPick.value = false
  historyDialogVisible.value = false
  withdrawDialogVisible.value = false
  trackDialogVisible.value = false
  taskDetailVisible.value = false
  exceptionDetailVisible.value = false
  projectId.value = ''
  layers.value = []
})
</script>

<style scoped>
.mt-8px {
  margin-top: 8px;
}
.mt-10px {
  margin-top: 10px;
}
.mt-12px {
  margin-top: 12px;
}
.w-100px {
  width: 100px;
}
.w-130px {
  width: 130px;
}
.w-190px {
  width: 190px;
}
.w-230px {
  width: 230px;
}
.w-300px {
  width: 300px;
}
.project-form {
  margin-top: 14px;
}
.location-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.table-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
.cell-note {
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}
.source-note {
  color: #64748b;
  font-size: 12px;
  line-height: 1.6;
}
.map-notice {
  color: #64748b;
  font-size: 12px;
}
.selected-detail {
  padding: 2px 0;
}
</style>
