"""Client POC 入口：實作在 mqtt-chat-core python-poc/chat_proto.py 的 Client。
指定語言版為 CMP client app（clientApp）。聊天先文字，圖片後加（base64 envelope）。"""
import sys
sys.path.insert(0, "../shared/python-poc")  # core submodule
from chat_proto import Client  # noqa: F401
