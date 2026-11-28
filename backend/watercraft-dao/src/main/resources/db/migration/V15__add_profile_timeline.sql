-- =============================================================================
-- watercraft · V15 关于页时间线入库
--
-- 之前时间线是写死在 About.vue 里的数组，后台改不了。
-- 加一列 timeline（jsonb 数组），并把这 5 段原样搬进去 —— 页面看起来没有任何变化，
-- 但从此可以在后台增删改。
--
-- 结构：[{ period, role, org, points: string[], tags: string[] }, ...]
-- =============================================================================

ALTER TABLE site_profile
    ADD COLUMN timeline jsonb NOT NULL DEFAULT '[]'::jsonb;

COMMENT ON COLUMN site_profile.timeline IS '经历';

UPDATE site_profile
SET timeline = '[
  {
    "period": "2023.7 - 至今",
    "role": "高级软件工程师",
    "org": "BYD",
    "points": [
      "负责制造执行系统（MES）的功能开发与现场落地，覆盖产线数据采集、工艺参数与设备状态",
      "与 PLC、上位机对接，处理实时数据链路上的异常与恢复",
      "用 Unity3D + Blender 做产线三维可视化，把数据表变成能看的车间模型"
    ],
    "tags": ["C#/.NET", "Java", "Python", "SQL Server", "Unity3D", "Blender", "MES", "PLC"]
  },
  {
    "period": "2021.11 - 2022.7",
    "role": "固件开发实习生",
    "org": "Intel",
    "points": ["FWOS 团队，RTOS / Zephyr 方向的固件开发与驱动调试", "用 Jira 跟进缺陷，参与代码评审"],
    "tags": ["RTOS", "Zephyr", "C", "Jira"]
  },
  {
    "period": "2021.7 - 2021.10",
    "role": "软件开发实习生",
    "org": "Huawei",
    "points": ["LTE 协议栈方向的开发与验证", "用 Python 写测试脚本，用 C++ 实现协议流程"],
    "tags": ["Python", "C++", "LTE"]
  },
  {
    "period": "2020.9 - 2023.6",
    "role": "软件工程 · 硕士",
    "org": "中国科学技术大学",
    "points": ["操作系统、计算机网络、编译原理、数据库系统、人工智能"],
    "tags": ["硕士"]
  },
  {
    "period": "2016.9 - 2020.6",
    "role": "水族科学与技术 · 本科",
    "org": "华中农业大学",
    "points": ["水生生物学、动物学、水产养殖学"],
    "tags": ["本科"]
  }
]'::jsonb
WHERE id = 1;
