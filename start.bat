@echo off
rem 模块负责人：组长（构建/启动脚本）
rem 双击即可运行 LifeOS（需本机已装 JDK 与 MySQL，且已执行 sql/schema.sql）
cd /d %~dp0
java -cp "out;lib\mysql-connector-java-8.0.11.jar" lifeos.App
pause