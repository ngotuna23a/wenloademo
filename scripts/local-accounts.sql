-- Local demonstration accounts. Apply accounts.sql and 002-account-usernames.sql first.
SET NAMES utf8mb4;
UPDATE accounts SET username='managerdemo',password_hash='600000:TRDcQsvvwDXLujEBr+whuQ==:28nMiS1qZUD9cOfJiqigZMCyXzlXrJKrvXkrDm4EO0s=' WHERE email='quanly@example.test' AND local_only=TRUE AND role='ADMIN';
INSERT INTO accounts(username,email,display_name,role,password_hash,local_only) SELECT 'managerdemo','quanly@example.test','Quản lý cửa hàng','ADMIN','600000:TRDcQsvvwDXLujEBr+whuQ==:28nMiS1qZUD9cOfJiqigZMCyXzlXrJKrvXkrDm4EO0s=',TRUE WHERE NOT EXISTS(SELECT 1 FROM accounts WHERE email='quanly@example.test' OR username='managerdemo');
UPDATE accounts SET username='customerdemo',password_hash='600000:DJiRQRqyzMSVd/Plv3dtcQ==:xA7MpR6VX2hWwgzWjDTVI+TSIrZwNJFhPsM0V3DfiXw=' WHERE email='khach@example.test' AND local_only=TRUE AND role='CUSTOMER';
INSERT INTO accounts(username,email,display_name,role,password_hash,local_only) SELECT 'customerdemo','khach@example.test','Minh Anh','CUSTOMER','600000:DJiRQRqyzMSVd/Plv3dtcQ==:xA7MpR6VX2hWwgzWjDTVI+TSIrZwNJFhPsM0V3DfiXw=',TRUE WHERE NOT EXISTS(SELECT 1 FROM accounts WHERE email='khach@example.test' OR username='customerdemo');
