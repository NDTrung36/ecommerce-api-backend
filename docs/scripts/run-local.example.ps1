$env:SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/ecommerce_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true"
$env:SPRING_DATASOURCE_USERNAME="root"
$env:SPRING_DATASOURCE_PASSWORD="<YOUR_LOCAL_MYSQL_PASSWORD>"
$env:JWT_SECRET="local-dev-secret-key-must-be-at-least-32-characters"
$env:JWT_EXPIRATION_MS="86400000"
$env:ORDER_PAYMENT_TIMEOUT_MINUTES="30"
$env:ORDER_PAYMENT_TIMEOUT_SCHEDULER_FIXED_RATE_MS="900000"

mvn spring-boot:run
