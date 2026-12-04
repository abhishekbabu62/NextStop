-- Remove only obsolete email/SMS verification state and one-time verification/reset tokens.
-- Customer/admin accounts, profile data, bookings, trains, and refunds remain untouched.
drop table if exists account_token;
alter table app_user drop column if exists email_verified;
alter table app_user drop column if exists phone_verified;
