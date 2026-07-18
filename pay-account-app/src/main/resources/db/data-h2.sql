-- 平台主体与科目种子数据

INSERT INTO account_owner (owner_id, owner_type, owner_name, status, create_time, update_time)
SELECT 0, 1, 'Platform', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM account_owner WHERE owner_id = 0 AND owner_type = 1);

INSERT INTO subject (subject_code, subject_name, subject_type, status)
SELECT '1002', '银行存款-备付金', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM subject WHERE subject_code = '1002');

INSERT INTO subject (subject_code, subject_name, subject_type, status)
SELECT '2001', '预收账款-用户', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM subject WHERE subject_code = '2001');

INSERT INTO subject (subject_code, subject_name, subject_type, status)
SELECT '2201', '应付账款-商户', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM subject WHERE subject_code = '2201');

INSERT INTO subject (subject_code, subject_name, subject_type, status)
SELECT '6001', '手续费收入', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM subject WHERE subject_code = '6001');
