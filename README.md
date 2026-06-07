# 家庭私厨

一个给三口之家解决“今天吃什么”的安卓小应用。它把家常菜单、下馆子选择、随机扭蛋、已点菜单和饭照记录放在一起，既能实用地点菜，也能让选饭这件事有点乐趣。

## 下载安装

可以直接下载仓库里的调试安装包：

[release/app-debug.apk](release/app-debug.apk)

安装说明：

1. 把 APK 发到安卓手机。
2. 手机打开 APK。
3. 如果系统提示“未知来源应用”，允许当前聊天软件或文件管理器安装应用。
4. 安装完成后打开“家庭私厨”。

说明：当前包是 debug 测试包，适合朋友试用；正式长期分发建议后续再做 release 签名包。

## 主要功能

- 在家吃：支持肉菜、素菜、凉菜、汤品、主食、饮品、预约菜等分类。
- 下馆子：预设火锅、烤肉、麻辣烫、炒菜、小吃、自助餐等选择。
- 随机扭蛋：点“随机”后滚动展示菜品图片和菜名，抽中的菜可以加入餐桌。
- 饭照记录：点“饭照”上传今天一桌饭的照片，保存到本机。
- 菜单维护：点“设置”可以新增、编辑、删除菜品，并给菜品上传图片。
- 已点菜单：点“选好了”保存本次菜单，右上角“已点”里可以查看、调整、分享、删除。
- 已点调整：保存后的菜单支持查看详情，并对菜品 `+1`、`-1`、删除，也能继续添加菜。

## 截图

### 主界面

![主界面](docs/screenshots/01-main.png)

### 随机扭蛋

![随机扭蛋](docs/screenshots/02-random-rolling.png)

### 已点菜单

![已点菜单](docs/screenshots/03-saved-list.png)

### 查看并调整菜单

![查看并调整菜单](docs/screenshots/04-saved-detail.png)

### 菜单维护

![菜单维护](docs/screenshots/05-settings.png)

## 本地构建

需要 Android SDK 和 JDK 17+。

```bash
export ANDROID_HOME=/home/hyk/android-sdk
export ANDROID_SDK_ROOT=/home/hyk/android-sdk
./gradlew :app:assembleDebug
```

构建后的 APK 在：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 数据说明

应用数据保存在手机本地，包括菜品、已点菜单、饭照路径和菜品图片路径。不同手机之间不会自动同步。
