from datetime import datetime, timedelta
from flask import Flask, render_template, request
from scrapes import get_all_today_schedules, WEEKDAYS

app = Flask(__name__)


@app.route("/")
def home():
    date_str_param = request.args.get("date")

    if date_str_param:
        try:
            selected_date = datetime.strptime(date_str_param, "%Y-%m-%d").date()
        except ValueError:
            selected_date = datetime.now().date()
    else:
        selected_date = datetime.now().date()

    weekday = WEEKDAYS[selected_date.weekday()]
    date_str = f"{weekday} {selected_date.day}.{selected_date.month}.{selected_date.year}"

    schedules = get_all_today_schedules(selected_date)

    prev_date = (selected_date - timedelta(days=1)).isoformat()
    next_date = (selected_date + timedelta(days=1)).isoformat()

    return render_template(
        "index.html",
        date_str=date_str,
        schedules=schedules,
        prev_date=prev_date,
        next_date=next_date
    )


if __name__ == "__main__":
    app.run(debug=True)