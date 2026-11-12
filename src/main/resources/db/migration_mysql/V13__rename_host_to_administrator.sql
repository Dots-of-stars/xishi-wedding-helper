UPDATE `family_member`
SET `name` = '管理员'
WHERE `role` = 'HOST'
  AND `name` = '总管';

UPDATE `task`
SET `owner_name` = '管理员'
WHERE `owner_name` = '总管';
