UPDATE `family_member`
SET `password` = '$2a$10$Ig3EQ4OYxq3WDrAZNH3Ax./3djTLkbk7JGgAFlP8rwQS0qxiwQxTW'
WHERE `role` IN ('GROOM', 'BRIDE', 'SIBLING')
  AND `password` = '888888';
