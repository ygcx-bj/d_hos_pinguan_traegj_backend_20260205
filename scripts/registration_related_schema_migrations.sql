-- =============================================================================
-- 报名相关 schema 变更汇总（按顺序执行，列/字典已存在则跳过对应语句）
-- 适用：MySQL 5.7+ / 8.0；后端 DataSourceInitializer 启动时会自动执行等效 ADD COLUMN
-- =============================================================================

-- ---------------------------------------------------------------------------
-- 1. 成员表：参与人员排序（PARTICIPANT.sort_order）
--    角色 LEADER（圈长）为应用层枚举，role 列 VARCHAR 无需改表
-- ---------------------------------------------------------------------------
ALTER TABLE registration_members
  ADD COLUMN sort_order INT NULL COMMENT '参与人员排序，仅 PARTICIPANT 使用';

ALTER TABLE registration_draft_members
  ADD COLUMN sort_order INT NULL COMMENT '参与人员排序，仅 PARTICIPANT 使用';

-- ---------------------------------------------------------------------------
-- 2. 草稿表：第一步「项目负责人」联系方式（若历史库尚未加）
--    对应前端 form.basic.projectLeader*，与成员表 LEADER（圈长）无关
-- ---------------------------------------------------------------------------
ALTER TABLE registration_drafts
  ADD COLUMN project_leader_name  VARCHAR(60) NULL COMMENT '项目负责人姓名',
  ADD COLUMN project_leader_phone VARCHAR(20) NULL COMMENT '项目负责人电话',
  ADD COLUMN project_leader_title VARCHAR(60) NULL COMMENT '项目负责人职称';

-- ---------------------------------------------------------------------------
-- 3. 正式报名表：第一步「项目负责人」联系方式（若历史库尚未加）
-- ---------------------------------------------------------------------------
ALTER TABLE registrations
  ADD COLUMN project_leader_name  VARCHAR(60) NULL COMMENT '项目负责人姓名',
  ADD COLUMN project_leader_phone VARCHAR(20) NULL COMMENT '项目负责人电话',
  ADD COLUMN project_leader_title VARCHAR(60) NULL COMMENT '项目负责人职称';

-- ---------------------------------------------------------------------------
-- 4. 报名自选机构等级、医院类型（字典 code）
-- ---------------------------------------------------------------------------
ALTER TABLE registration_drafts
  ADD COLUMN institution_level_code VARCHAR(64) NULL COMMENT '机构等级字典code(registration_institution_level)',
  ADD COLUMN hospital_type_code     VARCHAR(64) NULL COMMENT '医院类型字典code(hospital_type)';

ALTER TABLE registrations
  ADD COLUMN institution_level_code VARCHAR(64) NULL COMMENT '机构等级字典code(registration_institution_level)',
  ADD COLUMN hospital_type_code     VARCHAR(64) NULL COMMENT '医院类型字典code(hospital_type)';

-- ---------------------------------------------------------------------------
-- 5. 字典：医院类型（可在 字典配置 页维护）
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO dictionary_items (type, code, label, active, created_at) VALUES
('hospital_type', 'comprehensive', '综合医院', 1, NOW()),
('hospital_type', 'specialist', '专科医院', 1, NOW()),
('hospital_type', 'maternal_child', '妇幼保健机构', 1, NOW()),
('hospital_type', 'tcm', '中医医院/中西医结合医院', 1, NOW()),
('hospital_type', 'primary', '基层医疗卫生机构（社区卫生服务中心、卫生院等）', 1, NOW()),
('hospital_type', 'other', '其他', 1, NOW());

-- 报名机构等级字典（与机构档案 institution_level 独立，字典配置页类型：registration_institution_level）
INSERT IGNORE INTO dictionary_items (type, code, label, active, created_at) VALUES
('registration_institution_level', '三甲', '三级甲等', 1, NOW()),
('registration_institution_level', '三乙', '三级乙等', 1, NOW()),
('registration_institution_level', '三丙', '三级丙等', 1, NOW()),
('registration_institution_level', '二甲', '二级甲等', 1, NOW()),
('registration_institution_level', '二乙', '二级乙等', 1, NOW()),
('registration_institution_level', '一甲', '一级甲等', 1, NOW()),
('registration_institution_level', '一乙', '一级乙等', 1, NOW()),
('registration_institution_level', '未分级', '未分级', 1, NOW());
