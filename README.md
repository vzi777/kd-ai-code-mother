# kd-ai-code-mother

## 介绍
AI 零代码应用生成平台

## 结构化输出优化方式

1. 设置 max_tokens
```yaml
langchain4j:
  open-ai:
    chat-model:
      max-tokens: 8192
```

2. JSON Schema 配置
```yaml
langchain4j:
  open-ai:
    chat-model:
      strict-json-schema: true
      response-format: json_object
```

3. 添加字段描述
使用 @Description 注解，为字段添加描述信息

4. 提示词优化
最后一个技巧是在系统提示词中明确要求输出的JSON格式，这样可以进一步提高成功率


## 保存文件使用门面模式
![img1](https://pic.code-nav.cn/course_picture/1608440217629360130/ORVEUdvaktYXhFT6.webp)


## 优化代码
![img2](https://pic.code-nav.cn/course_picture/1608440217629360130/S2CK2YavtvFzhDRH.webp)


## 应用部署方案
![img3](https://pic.code-nav.cn/course_picture/1608440217629360130/qgMiswQNzqe9LQNk.webp)


## 工程项目生成
![img4](https://pic.code-nav.cn/course_picture/1608440217629360130/ykou20zszL3gfaMI.webp)

### AI 流式处理过程图
![img5](https://pic.code-nav.cn/course_picture/1608440217629360130/YYvsOP9syYHjk4YY.webp)


### AI 智能选择方案
![img6](https://pic.code-nav.cn/course_picture/1608440217629360130/5862Jm82YJYke6Qd.webp)


### LangGraph工作流结构
![img7](https://pic.code-nav.cn/course_picture/1608440217629360130/TXRVc36FSrQ6wZ4K.webp)


# 资源网站
1. 内容图片下载，Pexels：https://www.pexels.com/api/
2. 插画图片下载，u你Draw：https://undraw.co/


# 接入 ARMS 系统监控
项目启动命令增加：
```shell
-javaagent:D:/qiangdi/software/AliyunJavaAgent/aliyun-java-agent.jar
-Darms.licenseKey=gn8ukeaklt@bad927da84b596e
-Darms.appName=kd-ai-code-mother
```


# todolist
~~1. 用户管理增加修改功能~~
~~2. 增加demo项目工程，AI 生成时基于预定义模板生成~~
3. 增加历史版本功能
4. 增加管理自己的大模型 API_KEY 功能