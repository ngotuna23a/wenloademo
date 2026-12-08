"""Verify the documented SQL setup in a new disposable database."""
import argparse
from pathlib import Path
import re
import subprocess
from uuid import uuid4

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--disposable-db', action='store_true', required=True)
parser.parse_args()
database = 'webloa_setup_' + uuid4().hex
mysql = [r'C:\xampp\mysql\bin\mysql.exe', '--no-defaults', '--protocol=TCP', '--host=127.0.0.1',
         '--port=13316', '--user=root', '--default-character-set=utf8mb4', '--batch', '--skip-column-names']

def execute(query, selected=False):
    result = subprocess.run(mysql + ([database] if selected else []), input=query, capture_output=True, encoding='utf-8')
    assert result.returncode == 0, result.stderr
    return result.stdout.strip()

execute('CREATE DATABASE `' + database + '` CHARACTER SET utf8mb4')
try:
    sources = re.findall(r'SOURCE D:/Webbanloa/([^;]+);', Path('README.md').read_text(encoding='utf-8'))
    assert sources and sources[0] == 'products.sql' and 'sql/014-commerce-updates.sql' in sources
    for source in sources:
        execute(Path(source).read_text(encoding='utf-8-sig'), selected=True)
    assert execute('SELECT COUNT(*) FROM products', True) == '36'
    assert execute("SELECT COUNT(*) FROM accounts WHERE username IN('managerdemo','customerdemo') AND local_only=TRUE", True) == '2'
    assert execute('SELECT SUM(sales_count) FROM products', True) == '0'
    for table in ['order_notifications', 'order_refund_confirmations', 'support_conversations', 'order_returns']:
        execute('SELECT COUNT(*) FROM ' + table, True)
    execute(Path('sql/014-commerce-updates.sql').read_text(encoding='utf-8'), True)
    print('SETUP_SMOKE_PASS documented migrations, 36 products, demo accounts, new commerce tables and rerun')
finally:
    execute('DROP DATABASE `' + database + '`')
