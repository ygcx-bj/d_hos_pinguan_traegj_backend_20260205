#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""幂等执行 registration_related_schema_migrations.sql 中的变更"""
import pymysql

DB = {
    'host': 'gz-cdb-bq7gk3k5.sql.tencentcdb.com',
    'port': 63606,
    'user': 'root',
    'password': 'Yiguo9527_',
    'database': 'd_hos_pinguan_traegj_20260205',
    'charset': 'utf8mb4',
}

# (table, column, definition)
COLUMNS = [
    ('registration_members', 'sort_order', "INT NULL COMMENT '参与人员排序，仅 PARTICIPANT 使用'"),
    ('registration_draft_members', 'sort_order', "INT NULL COMMENT '参与人员排序，仅 PARTICIPANT 使用'"),
    ('registration_drafts', 'project_leader_name', "VARCHAR(60) NULL COMMENT '项目负责人姓名'"),
    ('registration_drafts', 'project_leader_phone', "VARCHAR(20) NULL COMMENT '项目负责人电话'"),
    ('registration_drafts', 'project_leader_title', "VARCHAR(60) NULL COMMENT '项目负责人职称'"),
    ('registrations', 'project_leader_name', "VARCHAR(60) NULL COMMENT '项目负责人姓名'"),
    ('registrations', 'project_leader_phone', "VARCHAR(20) NULL COMMENT '项目负责人电话'"),
    ('registrations', 'project_leader_title', "VARCHAR(60) NULL COMMENT '项目负责人职称'"),
    ('registration_drafts', 'institution_level_code', "VARCHAR(64) NULL COMMENT '机构等级字典code'"),
    ('registration_drafts', 'hospital_type_code', "VARCHAR(64) NULL COMMENT '医院类型字典code'"),
    ('registrations', 'institution_level_code', "VARCHAR(64) NULL COMMENT '机构等级字典code'"),
    ('registrations', 'hospital_type_code', "VARCHAR(64) NULL COMMENT '医院类型字典code'"),
]

DICT_ROWS = [
    ('hospital_type', 'comprehensive', '综合医院'),
    ('hospital_type', 'specialist', '专科医院'),
    ('hospital_type', 'maternal_child', '妇幼保健机构'),
    ('hospital_type', 'tcm', '中医医院/中西医结合医院'),
    ('hospital_type', 'primary', '基层医疗卫生机构（社区卫生服务中心、卫生院等）'),
    ('hospital_type', 'other', '其他'),
    ('registration_institution_level', '三甲', '三级甲等'),
    ('registration_institution_level', '三乙', '三级乙等'),
    ('registration_institution_level', '三丙', '三级丙等'),
    ('registration_institution_level', '二甲', '二级甲等'),
    ('registration_institution_level', '二乙', '二级乙等'),
    ('registration_institution_level', '一甲', '一级甲等'),
    ('registration_institution_level', '一乙', '一级乙等'),
    ('registration_institution_level', '未分级', '未分级'),
]


def column_exists(cur, table, column):
    cur.execute(
        """
        SELECT COUNT(*) FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = %s AND COLUMN_NAME = %s
        """,
        (table, column),
    )
    return cur.fetchone()[0] > 0


def main():
    conn = pymysql.connect(**DB)
    cur = conn.cursor()
    try:
        print('=== 1. ADD COLUMN (skip if exists) ===')
        for table, col, definition in COLUMNS:
            if column_exists(cur, table, col):
                print(f'  skip: {table}.{col} (already exists)')
                continue
            sql = f'ALTER TABLE `{table}` ADD COLUMN `{col}` {definition}'
            cur.execute(sql)
            print(f'  added: {table}.{col}')

        print('\n=== 2. INSERT IGNORE dictionary_items ===')
        for typ, code, label in DICT_ROWS:
            cur.execute(
                'INSERT IGNORE INTO dictionary_items (type, code, label, active, created_at) VALUES (%s,%s,%s,1,NOW())',
                (typ, code, label),
            )
            print(f'  dict: {typ}.{code} -> {label} (affected={cur.rowcount})')

        conn.commit()
        print('\n=== Done. Verify key columns ===')
        for table in ('registrations', 'registration_drafts', 'registration_members', 'registration_draft_members'):
            cur.execute(
                """
                SELECT COLUMN_NAME FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = %s
                  AND COLUMN_NAME IN ('sort_order','project_leader_name','institution_level_code','hospital_type_code')
                ORDER BY COLUMN_NAME
                """,
                (table,),
            )
            cols = [r[0] for r in cur.fetchall()]
            print(f'  {table}: {cols}')
    except Exception as e:
        conn.rollback()
        print('ERROR:', e)
        raise
    finally:
        conn.close()


if __name__ == '__main__':
    main()
