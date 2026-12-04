# JiuJiuWarps

基于 Artillex-Studios/AxPlayerWarps 1.19.0（a0f012e）的完整源码维护分支，保留原作者授权与归属。版本 1.19.1-jiujiu.2，目标 Folia 26.2 API / Java 25 构建环境，源代码编译目标 Java 21。

构建：安装 Maven 3.9 与 JDK 25，运行 `mvn -B -ntp -Dnet.bytebuddy.experimental=true verify`，产物 `target/JiuJiuWarps.jar`。依赖通过 pom.xml 中原作者仓库、Paper 仓库和 Maven Central 获取。

主指令 `/jiujiuwarps`、`/jjwarps`；管理指令 `/jiujiuwarpsadmin`、`/jjwarpsadmin`，权限与占位符前缀为 `jiujiuwarps`。配置目录为 `plugins/JiuJiuWarps`；不自动读取原插件数据库或原权限。已有原版数据须先单独规划迁移，不能仅改文件夹名称。

本分支修复玩家会话回流、异步队列无界、GUI 全量物品生成、跨区域刷新、访问记录逐次膨胀和关闭顺序；保留现有菜单功能与资源。仅 H2 已做自动化运行验证，外部数据库与第三方经济需另外验收；未完成长期满载或真人客户端验收，不保证消除所有 OOM 或崩溃风险。

内置简体中文默认资源：九个菜单、输入界面、帮助、操作反馈、分类、排序、货币名称及配置注释。首次启动生成可编辑的外置中文 YAML；已有配置不会自动强制覆盖，更新时须按当前配置合并文字。保留英文 cancel，额外支持“取消”退出聊天输入。技术ID、材料枚举和指令参数仍使用原格式。

以下为原作者说明：

**Bug Reports and Feature Requests:** https://github.com/Artillex-Studios/Issues

**Support:** https://dc.artillex-studios.com/

![axplayerwarps-banner](https://github.com/user-attachments/assets/3be94525-3746-45e7-82c4-cf58e14f9062)
