本项目是基于 [KelvinQiu802/llm-mcp-rag](https://github.com/KelvinQiu802/llm-mcp-rag) 的 Java 实现版本，用于学习和实践 LLM、MCP 和 RAG 技术。

该项目作者的演示视频位于 [LLM+MCP+RAG实战-从0无框架实现极简Agent客户端 OpenAI/智能体/大模型/AI/DeepSeek](https://www.bilibili.com/video/BV1dcRqYuECf/)
## 1
原来的项目用的JS，因为JS是动态类型，转换数据结构（比如把MCP的Tool转成OpenAI的Tool）写起来非常简洁，工具调用的参数传起来也很随意。
但换成Java这种强类型语言之后，一切都要显式定义好类型，得写很多映射代码，还要处理序列化。如果文档写得不太清楚，就会特别麻烦，一不小心就会把参数传错，比如把工具调用的内容传成LLM不认识的格式
## 2
在测试mcp client server的过程中，发现程序结束时并没有正常退出，原因是mcp在连接时调用了node服务，而在关闭mcp连接后，node服务并没有停止，因此程序一直不退出，解决办法为强制退出程序（或许有更正确的方式？）
## 3
在进行最终的测试时，发现嵌入prompt时总是返回403，可能是api的限制，无法短时间接入过多请求，将knowledge的内容删除两个后再进行测试就正常了