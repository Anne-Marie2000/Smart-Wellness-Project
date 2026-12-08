# Smart Employee Academy handover

## Admin walkthrough

1. Sign in with a Smart Wellness admin account. Use a test organization for training and screenshots.
2. Open **Education**. Add a title, category, audience, and guide text or attachment description. To include a PDF or video, select the attachment type and paste the hosted HTTPS link. Use storage with permissions that match the audience. Verify the material from a test account in the intended role.
3. Open **Surveys**. Choose the recipient company or all companies and add the questions. Set the opening and closing dates if needed. The closing day is inclusive in Mountain Time. The option to respond is disabled before opening and after closing.
4. Use **Employees** as an authorized company administrator to manage team members and issue Smart IDs. For launch, confirm the expiry and renewal workflow with the platform administrator.

## Environment settings

Set server credentials through the deployment's secret manager. Restart the backend after changing its environment.

| Feature | Settings to verify |
| --- | --- |
| Database | DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD |
| Wellness Assistant | OPENAI_API_KEY, OPENAI_CHAT_MODEL |
| Smart ID reminders | EXPIRY_NOTICE_EMAIL, SMTP_HOST, SMTP_PORT, SMTP_FROM, SMTP_USERNAME, SMTP_PASSWORD |

Use a synthetic question such as “Who are you?” to verify the AI response. Use a team-controlled mailbox for the reminder delivery test before setting the designated platform administrator's address.

## Client launch checks

- Confirm the approved host for PDF and video files and check access as a reader. The education library links to hosted material. Direct file uploads are pending.
- Confirm the WordPress site and WooCommerce test store, the products that grant access, and the expected behavior for new purchases, renewals, and cancellations. Integration is pending.
- Capture screenshots from the release build with fictional data. Review public onboarding, each role dashboard, the education library, surveys, and Smart ID management.
- Schedule the admin walkthrough and verify the admin can complete each task using a test organization.
