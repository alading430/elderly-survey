-- 社区养老调研系统 - MySQL 初始化脚本
-- 目标：阿里云服务器 bc108.com
-- 使用方法：mysql -u root -p < init.sql

CREATE DATABASE IF NOT EXISTS elderly_survey 
  DEFAULT CHARACTER SET utf8mb4 
  COLLATE utf8mb4_unicode_ci;

USE elderly_survey;

-- 问卷表
CREATE TABLE IF NOT EXISTS survey (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    status INT DEFAULT 1 COMMENT '1-进行中 2-已暂停 3-已关闭',
    start_time DATETIME,
    end_time DATETIME,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 问卷题目表
CREATE TABLE IF NOT EXISTS survey_question (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    survey_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL COMMENT 'single/multi/text/rank/number',
    title VARCHAR(500) NOT NULL,
    options TEXT COMMENT 'JSON数组字符串',
    sort_order INT DEFAULT 0,
    required TINYINT(1) DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (survey_id) REFERENCES survey(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 问卷答案表
CREATE TABLE IF NOT EXISTS survey_answer (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    survey_id BIGINT NOT NULL,
    respondent_id VARCHAR(64),
    community VARCHAR(100),
    extra_info TEXT COMMENT 'JSON扩展信息',
    duration_seconds INT,
    valid TINYINT(1) DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (survey_id) REFERENCES survey(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 题目-答案明细表
CREATE TABLE IF NOT EXISTS survey_answer_detail (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    answer_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    value TEXT,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (answer_id) REFERENCES survey_answer(id) ON DELETE CASCADE,
    FOREIGN KEY (question_id) REFERENCES survey_question(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 分析报告表
CREATE TABLE IF NOT EXISTS analysis_report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    survey_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    report_data TEXT COMMENT 'JSON格式分析数据',
    conclusion TEXT,
    created_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (survey_id) REFERENCES survey(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 索引
CREATE INDEX idx_survey_question_survey_id ON survey_question(survey_id);
CREATE INDEX idx_survey_answer_survey_id ON survey_answer(survey_id);
CREATE INDEX idx_survey_answer_detail_answer_id ON survey_answer_detail(answer_id);
CREATE INDEX idx_analysis_report_survey_id ON analysis_report(survey_id);
