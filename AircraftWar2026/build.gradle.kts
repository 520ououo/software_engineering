/*
 * 根项目构建配置
 * └─ plugins：声明可供子模块使用的 Android 应用插件版本
 */
// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
}