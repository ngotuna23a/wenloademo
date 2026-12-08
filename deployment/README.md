# Deploy Railway — TUNA SHOP

Link public [TUNA SHOP](https://tuna-shop-production.up.railway.app). Docker build Java 17 và chạy Tomcat 9. ROOT.war mở tại domain gốc, trang đầu chuyển tới /products. Build context dùng whitelist để giữ .env, Git, backup, log và dữ liệu local ngoài image.

## Trạng thái ngày 2026-12-08

Đã deploy service tuna-shop và MySQL 8 trên project tuna-shop-demo. 36 sản phẩm được khởi tạo từ seed/migrations của repository, cùng hai tài khoản demo public riêng. Database cloud tách khỏi demo local. Job database-init chạy một lần trong private network, đã kết thúc và không tự restart. MySQL không có TCP proxy public.

Owner đã duyệt dùng tối đa 5 USD credit trial trong 30 ngày. Railway từ chối hardlimit4,5 USD/4 USD vì chỉ nhận tối thiểu10 USD hoặc0, soft alert tối thiểu5 USD hoặc0. Không đặt được hạn mức4,5 USD/3 USD. Sau đó Owner đã chấp nhận dựa vào cơ chế Railway dừng khi5 USD credit cạn hoặc trial hết. Không nâng gói trả phí. Link này cần kiểm tra khả năng duy trì sau trial.

Quota trial đã đọc từ tài khoản gồm1 GB RAM/container,500 MB/volume và tối đa3 volume/project. Cấu hình khởi tạo dùng buffer128MB và MaxRAMPercentage60%; đã được thay bằng cấu hình Serverless ngày09/12/2026 ở phần cuối tài liệu. Đây là quota thời gian thử, cần đọc lại gói khi trial hết.

## Cấu hình app

| Biến | Giá trị |
| --- | --- |
| PORT | Railway cấp tự động, container mặc định8080, public domain target8080 |
| DB_URL | jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useUnicode=true&characterEncoding=UTF-8 |
| DB_USER | ${{MySQL.MYSQLUSER}} |
| DB_PASSWORD | ${{MySQL.MYSQLPASSWORD}} |
| SHOP_LOCAL_ACCOUNTS | false |
| SHOP_UPLOAD_DIR | /data/uploads |

Secret được giữ trong Railway Variables. Không đưa giá trị database password vào Git. App có volume tại /data, MySQL có volume tại /var/lib/mysql. Ảnh catalog nằm trong image, ảnh manager upload lưu ở volume riêng. Healthcheck /products, timeout 180 giây, retry tối đa3. Reverse proxy protocol header giúp cookie phiên có Secure khi truy cập HTTPS.

## Khởi tạo database

Service database-init dùng deployment/database.Dockerfile. Các biến DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD tham chiếu service MySQL qua private network. Script chỉ chấp nhận host .railway.internal, chạy migrations theo README gốc, bỏ tạo products khi bảng đã tồn tại. Hai hash demo account được cung cấp qua environment, không lưu trong file source. Restart policy NEVER.

Migration014 đã đổi sang information_schema cùng PREPARE/EXECUTE để dùng được trên MySQL 8 và MariaDB. Chạy lại setup và migration trên database disposable local PASS. Không chạy lại job seed cho mỗi lần cập nhật giao diện.

## Cập nhật ứng dụng

Hiện deployment được upload bằng CLI, chưa nối GitHub autodeploy. Từ checkout đã liên kết đúng project, chạy `railway up --service tuna-shop --detach`. Theo dõi `railway service list --json` và `railway logs --service tuna-shop --deployment --lines 50`. Trước khi update database cần backup và kiểm tra migration trên bản sao.

## Kiểm thử đã chạy

- Build container Railway thành công. Docker engine local chưa chạy, không dùng kết quả build local để khẳng định container.
- HTTPS200, cookie Secure/HttpOnly, catalog/gallery/filter/pagination/cart và toast2 giây PASS trên Chrome thật.
- Login hai vai trò, customer bị chặn admin, manager dashboard PASS.
- Upload WebP và đọc lại nội dung đúng SHA256. Database/tài khoản/đơn và ảnh upload giữ được sau restart MySQL/app.
- Đặt một đơn COD demo, gửi lại requestKey trả cùng đơn, hủy và xác nhận số tồn khôi phục PASS. Đơn QA được giữ ở trạng thái đã hủy trong database demo.
- CUSTOMER_REFINEMENT_PASS trên7 chiều rộng360/390/768/1024/1280/1440/1920, gồm chi tiết đơn và checkout ở domain gốc.
- Review độc lập đã rà Docker, bootstrap, migration và xử lý context path. Góp ý line endings đã xử lý bằng .gitattributes cho deployment/*.sh.

Tài liệu tham khảo gồm [Dockerfile](https://docs.railway.com/builds/dockerfiles), [Variables](https://docs.railway.com/variables) và [trial](https://docs.railway.com/pricing/free-trial).

## Vận hành Claude chatbot

- Service tuna-shop giữ ANTHROPIC_API_KEY trong Railway Variables. SHOP_BOT_ENABLED mặc địnhfalse, public hiệntrue. Không ghi key vào.env, browser hoặc logs.
- Migration017 mở rộng chat role BOT, thêm bot_disabled/bot_revision, jobs idempotency và usage counter. Trước migration, job giữ bản sao hai bảng chat trong support_conversations_before_bot_20261208 và support_messages_before_bot_20261208, cùng private database. Backup này là snapshot lúc nâng cấp, không phải backup liên tục.
- Với database đã hoạt động, service database-init dùng SHOP_BOT_MIGRATION_ONLY=true và restart policyNEVER. Upload bằng railway up --service database-init --detach để chỉ áp017, không chạy seed/catalog. Log thành công SHOP_BOT_SCHEMA_READY. Không đặt cờ này cho database mới cần đầy đủ migrations.
- Cập nhật app sau migration bằng railway up --service tuna-shop --detach. Migration additive, tắt bot bằng SHOP_BOT_ENABLED=false vẫn đọc được lịch sử BOT và giữ chat nhân viên.
- Model cố định claude-haiku-5-5, max_tokens128 và thinking disabled. Deadline12s, không tools/redirect/retry. Limits30 calls/day toàn shop,10/conversation/day,500 lifetime dùng database lock và reservation trước call, kể cả call lỗi. Không reset counter qua giao diện khách. Muốn thay quota/model cần sửa code và kiểm thử lại, không đổi tùy tiện bằng request.
- Manager reply tự tắt AI; người dùng có thể bật lại. Revision ngăn reply cũ xuất hiện sau khi chuyển qua lại nhân viên. API timeout/HTTP lỗi trả fallback và lưu log status/class, không ghi prompt, response hoặc secret.
- Kiểm tra usage qua support_bot_usage, job qua support_bot_jobs trong private database. 1970-01-01 là counter lifetime. Quota là giới hạn request/token, không phải spending cap của tài khoản Anthropic. Các ứng dụng khác dùng cùng key nằm ngoài hạn mức của shop.
- Đã xác nhận hai paid API calls trên public, gồm loa theo budget và tai nghe chống ồn, cùng kiểm tra replay không gọi trùng. Smoke ban đầu sai assumption ID31 của database test; đã đối chiếu ID thực của cloud qua catalog và pass, không thay dữ liệu sản phẩm để khớp test.

Key và chi phí Claude độc lập với5USD credit Railway. Không nâng gói Railway hoặc thay hard spending limit trong đợt này.

## 09/12/2026 — Serverless và kiểm soát credit

Cả tuna-shop và MySQL đã được cấu hình Serverless, một replica/service, trần500MB RAM và1vCPU/service. Đây là mức trần; mức tiêu thụ thực tế được đo qua metrics. Không thay volume hoặc nâng gói. Project dùng MySQL, không cóSQLite: giữ mysql-volume tại /var/lib/mysql và tuna-shop-volume tại /data, mỗi volume500MB.

JVM dùng heap32–192MiB, metaspace tối đa128MiB, codecache48MiB, stack512KiB, SerialGC và ActiveProcessorCount1. Tomcat tối đa20worker,2spare. MySQL giữ InnoDB buffer64MiB, max_connections30, threadcache4 vàtablecache128. JDBC connect timeout15giây ở modeServerless để chờ database coldwake. Đo ban đầu sau deploy qua metrics thấy app khoảng0,200–0,214GB và MySQL khoảng0,237GB; đây là mẫu idle, không phải benchmark tải lớn.

SHOP_SERVERLESS=true tắt scheduler kiểm tra đơn mỗi phút. OrderExpiryFilter xử lý tối đa một batch100đơn quá hạn khi có request, cách tối thiểu60giây và không chạy đồng thời. Trong lúc app ngủ không có tác vụ xử lý đơn; lần truy cập tiếp theo cập nhật đơn quá hạn. Kiểm tra thanh toán ở DAO vẫn từ chối xác nhận thanh toán quá hạn.

Các poller chat, notification, inbox và dashboard chỉ chạy khi tab visible và có tương tác gần đây. Sau60giây không có pointer/key/wheel/touch hoặc khi tabẩn, polling dừng; thao tác thật/đổi sang tab sẽ cập nhật lại. Phản hồi polling, scroll/focus do render không tự gia hạn hoạt động. Không cài uptime-ping hoặc cronkeepalive. Request thật từ người xem/monitor bên ngoài vẫn có thể giữ app thức.

Tomcat StandardManager lưu sessions.ser tại /data để giữ login/giỏguest/guestchat identity khi dừng graceful. File nằm ngoài webroot và thư mục /data/uploads. Session vẫn timeout30phút; cơ chế này không bảo đảm giữ session sau crash/OOM hoặc khi host cưỡng bức dừng không graceful. Tài khoản, giỏ đã lưu và đơn trong MySQL vẫn dùng volume database.

Railway chỉ áp Serverless khi tạo container. APIserviceInstanceUpdate=true chưa đủ. Trong đợt này deploymentRedeploy/redeploy dùng lại manifestcũ; MySQL phải dùng mutationserviceInstanceDeploy để tạo deployment với cấu hình mới. App được upload/build mới bằng railwayup. Sau deploy đã đọc lại latestDeployment.meta.serviceManifest.deploy.sleepApplication=true cho cả2service cùng replica/limits; không dựa riêng vào cờ UI.

Kiểm chứng đọc control-plane, không ping app/DB

```powershell
.\scripts\check-railway-serverless.ps1
```

Script yêu cầuRailwayCLI đã login và link đúngproject; mặc định environmentproduction. AppliedServerless phảiTrue, không chỉConfiguredServerless. StatusSUCCESS hoặcSLEEPING là trạng thái hợp lệ sau deployment. Không dùng script này như một lịch keepalive.

HardUsageLimit Compute5USD bị backend từ chối với lỗi tối thiểu10USD hoặc0. Không đặt10USD vì vượt credit; không đặt0 vì không phải giới hạn chi tiêu0USD. Compute limit hiện chưa được thiết lập. Đã xác minh tài khoản vẫntrial, không cópaymentmethod, còn khoảng4,95USD tại baseline. Không đổi gói hoặc thêmthẻ. Mức5USD của RailwayAgent là limit khác, không phải Compute limit hay ClaudeAPI. Vẫn dùng cơ chế dừng khi hếtcredit/trial theo gói hiện tại.

Serverless giảm compute khi idle; volume storage vẫn tiêu thụ credit. Giữ hai volume trial không đồng nghĩa cam kết duy trì miễn phí sautrial. Xem [Serverless](https://docs.railway.com/deployments/serverless) và [Cost control](https://docs.railway.com/pricing/cost-control). Không tự nâng gói để vượt giới hạn.

Kiểm thử local gồm48Java regression,99botunit,10serverlesschecks,27commercechecks với --serverless, và browser idle/resume cho catalog/chat, managerdashboard/inbox/notification đềuPASS. Reviewer độc lập không có blocker đã xác minh. Kết quả thực nghiệm sleep/wake và persistence được bổ sung tại HANDOFF sau khi hết cửa sổ idle.

### Xác minh thực tế sau deployment

Đã quan sát cả app và MySQL tựSLEEPING khi không có traffic, rồi publicURL tựwake. Vòngcuối sau bản retry chỉmởconnection trảHTTP200 ngayrequestđầu trong8,56giây; giỏguest vàhashảnhupload giữ nguyên. Vòngđầu trướcretry có503rồi200, log08S01; đã giữcảbằngchứng trước/sau ởHANDOFF. Thời gian cả2sleep được quan sát371,9giây và683,22giây, nên không coi mốc5–10phút là cam kết chính xác.

Sau wake đã kiểmtra các routeJSP/manager chỉđọc, không cóOOM trongphạm vi smoke. 6unitchecks bổsung xácnhận retryconnection tốiđa3lượt, delay1s/2s, chỉSQLstate08, khôngretryauth/SQLstatement/transaction; xửlýinterrupt đúng. CIcode86c5500PASS. Nội dung test/log tạm ở build/serverless-final, không chứa cookie/token. Session persistence đãđược kiểmchứng cho graceful sleep; giới hạn crash/OOM vẫn như phần trên.
