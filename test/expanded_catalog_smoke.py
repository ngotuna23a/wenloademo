"""Read-only verification of the expanded catalog, detail pages and local product media."""
import argparse
import concurrent.futures
import re
import subprocess
from html.parser import HTMLParser
from urllib.request import urlopen
from urllib.parse import urlsplit
from http_smoke import Catalog


class Gallery(HTMLParser):
    def __init__(self, text):
        super().__init__()
        self.images = []
        self.specs = 0
        self.feed(text)

    def handle_starttag(self, tag, attributes):
        attrs = dict(attributes)
        if tag == "a" and "data-gallery-thumb" in attrs:
            self.images.append(attrs["href"])
        if tag == "dt":
            self.specs += 1


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", required=True)
    parser.add_argument("--database", required=True)
    parser.add_argument("--mysql-bin", required=True)
    args = parser.parse_args()
    if urlsplit(args.url).hostname != "127.0.0.1" or args.database not in {"webloa", "webloa_redesign_verify"}:
        parser.error("Use the local or verification shop database.")
    base = args.url.rstrip("/")

    def sql(query):
        return subprocess.run([args.mysql_bin, "--no-defaults", "--protocol=TCP", "--host=127.0.0.1",
                               "--port=13316", "--user=root", "--batch", "--skip-column-names",
                               args.database, "-e", query], capture_output=True, text=True, check=True).stdout.strip()

    def page(route):
        with urlopen(base + route, timeout=15) as response:
            assert response.status == 200
            return response.read().decode()

    expected = list(map(int, sql("SELECT id FROM products WHERE active=TRUE ORDER BY FLOOR(price*(100-discount_percent)/100) DESC,id").splitlines()))
    actual = []
    for number in range(1, (len(expected) + 11)//12 + 1):
        rows = Catalog(page("/products?page=" + str(number))).products
        assert 0 < len(rows) <= 12
        actual.extend(rows)
    assert actual == expected and len(set(actual)) == len(actual)
    expanded = list(map(int, sql("SELECT id FROM products WHERE catalog_key LIKE 'expanded-%' ORDER BY id").splitlines()))
    assert len(expanded) == 21
    images = []
    for product in expanded:
        gallery = Gallery(page("/products?id=" + str(product)))
        assert len(gallery.images) == 3 and len(set(gallery.images)) == 3 and gallery.specs >= 3, product
        assert all(re.fullmatch(r"images/catalog-[a-z0-9]+-[123]\.webp", image) for image in gallery.images)
        images.extend(gallery.images)

    def check_image(path):
        with urlopen(base + "/" + path, timeout=15) as response:
            data = response.read()
            assert response.status == 200 and response.headers.get_content_type() == "image/webp"
            assert data[:4] == b"RIFF" and data[8:12] == b"WEBP", path
    with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
        list(pool.map(check_image, images))
    print(f"PASS {len(expected)} paginated products, 21 expanded detail pages, 63 gallery images and specifications")


if __name__ == "__main__":
    main()
